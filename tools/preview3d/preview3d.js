import * as THREE from 'three';
import { OrbitControls } from 'three/addons/controls/OrbitControls.js';

const msg = document.getElementById('msg');
const canvas = document.getElementById('view');

// --- the same tilt presets as the game (Camera3D / SPDSettings) ---
const PRESETS = [
  { label: '15°', tilt: 15 }, { label: '35°', tilt: 35 }, { label: '50°', tilt: 50 },
  { label: '60° (default)', tilt: 60 }, { label: '75°', tilt: 75 }, { label: 'Flat', tilt: 90 },
];
let tiltDeg = 60;

// --- two small rooms, same legend and same JSON table for both.
// Legend: # wall, . floor, D door, ~ water, O chasm, g grass
// indices follow DungeonTileSheet / tiles3d.json (0 FLOOR, 24 CHASM, 48 FLAT_WALL, 56 FLAT_DOOR, 32 WATER)
// Only the tileset texture changes between levels; heights come from the JSON, so
// no new numbers are added here.
const LEVELS = {
  sewers: {
    label: 'Sewers', tiles: './assets/tiles_sewers.png',
    grid: [
      '################',
      '#....#....#....#',
      '#....D....D.~~.#',
      '#....#....#....#',
      '##D##########..#',
      '#....#....#....#',
      '#.gg.#.OO.#..D.#',
      '#....#....#....#',
      '################',
    ],
    hero: { x: 2, y: 2 }, mobs: [{ x: 8, y: 2 }, { x: 11, y: 6 }],
  },
  prison: {
    label: 'Prison', tiles: './assets/tiles_prison.png',
    grid: [
      '################',
      '#....#....#....#',
      '#..D.#.O..D.~~.#',
      '#...##....#....#',
      '##D#####D#######',
      '#....#....#..O.#',
      '#.gg.#....D....#',
      '#....#....#....#',
      '################',
    ],
    hero: { x: 2, y: 2 }, mobs: [{ x: 8, y: 2 }, { x: 11, y: 6 }],
  },
};
let current = 'sewers';

const tileIndex = (ch) => ({ '#': 48, '.': 0, D: 56, '~': 32, O: 24, g: 2 }[ch] ?? 0);

async function loadJson() {
  const r = await fetch('./tiles3d.json');
  if (!r.ok) throw new Error('tiles3d.json HTTP ' + r.status);
  return r.json();
}

function uvRect(index, cols) {
  const cx = index % cols, cy = Math.floor(index / cols);
  return [cx / cols, cy / cols, (cx + 1) / cols, (cy + 1) / cols];
}

function paletteColour(img, index, cols, tilePx) {
  const off = document.createElement('canvas');
  off.width = img.width; off.height = img.height;
  const ctx = off.getContext('2d');
  ctx.drawImage(img, 0, 0);
  const cx = index % cols, cy = Math.floor(index / cols);
  const d = ctx.getImageData(cx * tilePx, cy * tilePx, tilePx, tilePx).data;
  let r = 0, g = 0, b = 0, n = 0;
  for (let i = 0; i < d.length; i += 4) {
    if (d[i + 3] < 16) continue;
    r += d[i]; g += d[i + 1]; b += d[i + 2]; n++;
  }
  if (!n) return new THREE.Color(0x8a7a5f);
  return new THREE.Color((r / n) / 255, (g / n) / 255, (b / n) / 255).multiplyScalar(0.7);
}

function quad(positions, uvs, colors, idx, corners, uv, color) {
  const base = positions.length / 3;
  for (const [x, y, z] of corners) positions.push(x, y, z);
  uvs.push(uv[0], uv[1], uv[2], uv[1], uv[2], uv[3], uv[0], uv[3]);
  for (let i = 0; i < 4; i++) colors.push(color.r, color.g, color.b);
  idx.push(base, base + 1, base + 2, base, base + 2, base + 3);
}

async function main() {
  const data = await loadJson();
  const table = new Map(data.tiles.map(t => [t.index, t]));
  const fb = data.fallback || {};
  const entryFor = (index) => {
    if (table.has(index)) return table.get(index);
    if (index < 0) return fb.nullIndex || { height: 0, look: 'HOLE' };
    if (index >= (fb.wallsInternalIndex ?? 144)) return fb.defaultWall || { height: 1, look: 'BLOCK' };
    if (index >= (fb.flatWallIndex ?? 48)) return fb.defaultWall || { height: 1, look: 'BLOCK' };
    return fb.defaultFloor || { height: 0.25, look: 'FLAT' };
  };

  const renderer = new THREE.WebGLRenderer({ canvas, antialias: true });
  renderer.setPixelRatio(Math.min(devicePixelRatio, 2));
  const scene = new THREE.Scene();
  scene.background = new THREE.Color(0x000000);
  const camera = new THREE.PerspectiveCamera(55, 1, 0.1, 500);
  const controls = new OrbitControls(camera, canvas);
  controls.enableDamping = false;

  const texLoader = new THREE.TextureLoader();
  const loadTex = (url) => new Promise((res, rej) => texLoader.load(url, res, undefined, rej));
  const COLS = data.sheetColumns || 16;

  let levelGroup = null;
  let cutouts = [];

  async function loadRaw(url) {
    return new Promise((res) => {
      const i = new Image(); i.onload = () => res(i); i.src = url;
    });
  }

  async function buildLevel(key) {
    const def = LEVELS[key];
    const grid = def.grid, W = grid[0].length, H = grid.length;
    const HERO = def.hero, MOBS = def.mobs;

    const tilesImg = await loadTex(def.tiles);
    tilesImg.magFilter = THREE.NearestFilter;
    tilesImg.minFilter = THREE.NearestFilter;
    tilesImg.colorSpace = THREE.SRGBColorSpace;
    const rawTiles = await loadRaw(def.tiles);

    const group = new THREE.Group();
    const positions = [], uvs = [], colors = [], idx = [];
    const white = new THREE.Color(1, 1, 1);
    const cache = new Map();
    const sideCol = (index) => {
      if (!cache.has(index)) cache.set(index, paletteColour(rawTiles, index, COLS, data.tileSize || 16));
      return cache.get(index);
    };

    for (let y = 0; y < H; y++) for (let x = 0; x < W; x++) {
      const e = entryFor(tileIndex(grid[y][x]));
      if (e.look === 'HOLE' || e.height <= 0) continue;
      const index = tileIndex(grid[y][x]);
      const uv = uvRect(index, COLS);
      const v = [1 - uv[3], 1 - uv[1]];
      const rot = [uv[0], v[0], uv[2], v[0], uv[2], v[1], uv[0], v[1]];
      const inset = e.look === 'COLUMN' ? 0.22 : 0;
      const x0 = x + inset, x1 = x + 1 - inset, z0 = y + inset, z1 = y + 1 - inset;
      const top = e.height;
      if (e.look === 'DOOR') {
        quad(positions, uvs, colors, idx, [[x0, 0, z0], [x1, 0, z0], [x1, 0, z1], [x0, 0, z1]], rot, white);
        quad(positions, uvs, colors, idx, [[x0, top * .55, z1], [x1, top * .55, z1], [x1, top, z1], [x0, top, z1]], rot, sideCol(index));
        continue;
      }
      quad(positions, uvs, colors, idx, [[x0, top, z0], [x1, top, z0], [x1, top, z1], [x0, top, z1]], rot, white);
      const sc = sideCol(index);
      quad(positions, uvs, colors, idx, [[x0, 0, z1], [x1, 0, z1], [x1, top, z1], [x0, top, z1]], rot, sc.clone().multiplyScalar(.85));
      quad(positions, uvs, colors, idx, [[x1, 0, z0], [x0, 0, z0], [x0, top, z0], [x1, top, z0]], rot, sc.clone().multiplyScalar(.65));
      quad(positions, uvs, colors, idx, [[x1, 0, z1], [x1, 0, z0], [x1, top, z0], [x1, top, z1]], rot, sc.clone().multiplyScalar(.75));
      quad(positions, uvs, colors, idx, [[x0, 0, z0], [x0, 0, z1], [x0, top, z1], [x0, top, z0]], rot, sc.clone().multiplyScalar(.55));
    }

    const geo = new THREE.BufferGeometry();
    geo.setAttribute('position', new THREE.Float32BufferAttribute(positions, 3));
    geo.setAttribute('uv', new THREE.Float32BufferAttribute(uvs, 2));
    geo.setAttribute('color', new THREE.Float32BufferAttribute(colors, 3));
    geo.setIndex(idx);
    geo.computeVertexNormals();
    group.add(new THREE.Mesh(geo, new THREE.MeshBasicMaterial({ map: tilesImg, vertexColors: true })));

    // fog demo, dim levels matched to the 2D FogOfWar: visited/mapped tiles
    // get a 60% black overlay (alpha 0x99 in 2D), so 40% of the tile shows.
    // Mapped tiles also carry the 2D blue tint (0x193366). Unseen = solid black.
    const fogGroup = new THREE.Group();
    fogGroup.userData.isFog = true;
    fogGroup.visible = document.getElementById('fog').checked;
    const dist = (x, y) => Math.abs(x - HERO.x) + Math.abs(y - HERO.y);
    for (let y = 0; y < H; y++) for (let x = 0; x < W; x++) {
      if (dist(x, y) <= 4) continue; //seen: no overlay
      const mappedTile = dist(x, y) <= 7;
      const m = new THREE.Mesh(
        new THREE.PlaneGeometry(1, 1),
        new THREE.MeshBasicMaterial({
          color: mappedTile ? 0x193366 : 0x000000,
          transparent: true, opacity: mappedTile ? 0.6 : 1
        })
      );
      m.rotation.x = -Math.PI / 2;
      m.position.set(x + .5, 1.05, y + .5);
      fogGroup.add(m);
    }
    group.add(fogGroup);

    cutouts = [];
    async function addCutout(url, frameW, frameH, tx, ty, frameRow = 0) {
      const tex = await loadTex(url);
      tex.magFilter = THREE.NearestFilter; tex.minFilter = THREE.NearestFilter;
      tex.colorSpace = THREE.SRGBColorSpace;
      let wTiles = frameW / 16, hTiles = frameH / 16;
      if (hTiles > 1.6) { const s = 1.6 / hTiles; wTiles *= s; hTiles = 1.6; }
      tex.repeat.set(frameW / tex.image.width, frameH / tex.image.height);
      tex.offset.set(0, frameRow === 0 ? 1 - frameH / tex.image.height : 1 - (frameRow + 1) * frameH / tex.image.height);
      const m = new THREE.Mesh(
        new THREE.PlaneGeometry(wTiles, hTiles),
        new THREE.MeshBasicMaterial({ map: tex, transparent: true, side: THREE.DoubleSide })
      );
      m.geometry.translate(0, hTiles / 2, 0);
      m.position.set(tx + .5, 0, ty + .5);
      cutouts.push(m); group.add(m);
      return m;
    }
    await addCutout('./assets/warrior.png', 12, 15, HERO.x, HERO.y, 1);
    await addCutout('./assets/rat.png', 16, 15, MOBS[0].x, MOBS[0].y);
    await addCutout('./assets/brute.png', 12, 16, MOBS[1].x, MOBS[1].y);

    return { group, W, H };
  }

  function placeCamera(W, H) {
    const cx = W / 2, cz = H / 2;
    const t = THREE.MathUtils.degToRad(tiltDeg);
    const dist = 16;
    camera.position.set(cx, dist * Math.sin(t), cz + dist * Math.cos(t));
    if (tiltDeg >= 89.9) camera.up.set(0, 0, -1); else camera.up.set(0, 1, 0);
    camera.lookAt(cx, 0, cz);
    controls.target.set(cx, 0, cz);
    controls.update();
  }

  async function showLevel(key) {
    current = key;
    const built = await buildLevel(key);
    if (levelGroup) {
      scene.remove(levelGroup);
      levelGroup.traverse((o) => {
        if (o.geometry) o.geometry.dispose();
        if (o.material) { if (o.material.map) o.material.map.dispose(); o.material.dispose(); }
      });
    }
    levelGroup = built.group;
    scene.add(levelGroup);
    placeCamera(built.W, built.H);
    document.getElementById('fog').onchange = (e) => {
      levelGroup.children.forEach(c => { if (c.userData && c.userData.isFog) c.visible = e.target.checked; });
    };
    msg.textContent = LEVELS[key].label + ' level drawn from tiles3d.json · drag to orbit, buttons set the tilt preset.';
  }

  const levelDiv = document.getElementById('level');
  if (levelDiv) {
    for (const [key, def] of Object.entries(LEVELS)) {
      const b = document.createElement('button');
      b.textContent = def.label;
      b.dataset.level = key;
      if (key === current) b.classList.add('active');
      b.onclick = () => {
        levelDiv.querySelectorAll('button').forEach(x => x.classList.remove('active'));
        b.classList.add('active');
        showLevel(key);
      };
      levelDiv.appendChild(b);
    }
  }

  const tiltDiv = document.getElementById('tilt');
  for (const p of PRESETS) {
    const b = document.createElement('button');
    b.textContent = p.label;
    if (p.tilt === tiltDeg) b.classList.add('active');
    b.onclick = () => {
      tiltDeg = p.tilt;
      tiltDiv.querySelectorAll('button').forEach(x => x.classList.remove('active'));
      b.classList.add('active');
      const def = LEVELS[current];
      placeCamera(def.grid[0].length, def.grid.length);
    };
    tiltDiv.appendChild(b);
  }

  function resize() {
    const w = canvas.clientWidth || innerWidth, h = canvas.clientHeight || innerHeight;
    renderer.setSize(w, h, false);
    camera.aspect = w / h;
    camera.updateProjectionMatrix();
  }
  addEventListener('resize', resize);
  resize();

  await showLevel(current);

  const flat = new THREE.Vector3();
  renderer.setAnimationLoop(() => {
    for (const m of cutouts) {
      flat.set(m.position.x - camera.position.x, 0, m.position.z - camera.position.z);
      m.rotation.y = Math.atan2(flat.x, flat.z);
    }
    controls.update();
    renderer.render(scene, camera);
  });
}

main().catch((e) => { msg.textContent = 'error: ' + e.message + ' — serve this folder over http (python3 -m http.server), not file://'; console.error(e); });
