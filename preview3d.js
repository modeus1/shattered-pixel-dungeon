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
{ const tp = new URLSearchParams(location.search).get('tilt'); if (tp !== null) { const v = parseFloat(tp); if (!isNaN(v) && v >= 0 && v <= 90) tiltDeg = v; } } //Part 5: ?tilt=15..90 for tilt-end shots

// --- five small rooms, one per region. How a tileset is chosen per depth:
//    the game level class for Dungeon.depth picks the sheet (tilesTex());
//    the JSON mirrors that with tilesets.<name>.depth ranges, and the active
//    layer overrides the base table. The preview does the same below.
// Legend: # wall, . floor, D door, ~ water, O chasm, g grass, S statue,
//         R region deco, L embers/lava, P pedestal, E entrance stairs, X exit stairs
// indices follow DungeonTileSheet / tiles3d.json (0 FLOOR, 3 EMBERS, 20 PEDESTAL,
// 24 CHASM, 48 FLAT_WALL, 56 FLAT_DOOR, 32 WATER, 72 FLAT_STATUE, 74 REGION_DECO)
// Only the tileset texture + JSON override layer change; no height numbers here.
const LEVELS = {
  sewers: {
    label: 'Sewers', depth: [1, 5], tiles: './assets/tiles_sewers.png',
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
    label: 'Prison', depth: [6, 10], tiles: './assets/tiles_prison.png',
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
  caves: {
    label: 'Caves', depth: [11, 15], tiles: './assets/tiles_caves.png', water: './assets/water2.png',
    grid: [
      '################',
      '#E...#....#..R.#',
      '#....D.LL.D.~~~#',
      '#....#....#....#',
      '##D#######D##..#',
      '#....#..S.#....#',
      '#.OO.#.LL.#..P.#',
      '#....#....#..X.#',
      '################',
    ],
    hero: { x: 2, y: 2 }, mobs: [{ x: 8, y: 2 }, { x: 11, y: 6 }],
  },
  city: {
    label: 'City', depth: [16, 20], tiles: './assets/tiles_city.png', water: './assets/water3.png',
    grid: [
      '################',
      '#E...#....#..R.#',
      '#....D....D.~~~#',
      '#.S..#....#....#',
      '##D#######D##..#',
      '#....#....#....#',
      '#.OO.#.S..D..P.#',
      '#....#....#..X.#',
      '################',
    ],
    hero: { x: 2, y: 2 }, mobs: [{ x: 8, y: 2 }, { x: 11, y: 6 }],
  },
  halls: {
    label: 'Halls', depth: [21, 25], tiles: './assets/tiles_halls.png', water: './assets/water4.png',
    grid: [
      '################',
      '#E...#....#..R.#',
      '#....D.L..D.~~~#',
      '#....#....#....#',
      '##D#######D##..#',
      '#.R..#..S.#....#',
      '#....#.LL.#..P.#',
      '#....#....#..X.#',
      '################',
    ],
    hero: { x: 2, y: 2 }, mobs: [{ x: 8, y: 2 }, { x: 11, y: 6 }],
  },
  cutaway: {
    label: 'Cut-away (wall before hero)',
    depth: [1, 5], tiles: './assets/tiles_sewers.png',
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
    hero: { x: 8, y: 1 }, mobs: [{ x: 2, y: 2 }, { x: 11, y: 6 }],
  },
};
let current = 'sewers';
if (new URLSearchParams(location.search).get('level') === 'cutaway') current = 'cutaway';
let currentDepth = 1;
// Part 4: camera turn in eight 45-degree steps, hero centred.
// ?yaw=0..7 picks the step (for screenshots); ?cut=before|after picks the
// cut-away state for the wall-before-hero level. The turn changes only
// the camera position, exactly like Camera3D in the game.
const params0 = new URLSearchParams(location.search);
let yawStep = params0.has('yaw') ? (parseInt(params0.get('yaw'), 10) || 0) : 0;
yawStep = ((yawStep % 8) + 8) % 8;
let cutMode = params0.get('cut') || 'after';
let cutWalls = new Set(); // tile keys on the camera->hero line (recomputed per build)

const tileIndex = (ch) => ({ '#': 48, '.': 0, D: 56, '~': 32, O: 24, g: 2, S: 72, R: 74, L: 3, P: 20, E: 16, X: 60 }[ch] ?? 0);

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
  const tilesetLayers = {};
  for (const [name, ts] of Object.entries(data.tilesets || {})) {
    tilesetLayers[name] = { depth: ts.depth || [1, 25], jitter: ts.heightJitter || 0,
      map: new Map((ts.tiles || []).map(t => [t.index, t])) };
  }
  const jitterFor = (x, y, index, e) => {
    const ts = tilesetLayers[current];
    if (!ts || !ts.jitter || (e.look !== 'BLOCK' && e.look !== 'FLAT')) return e.height;
    const seed = ((x * 73856093) ^ (y * 19349663) ^ (index * 83492791)) & 0xffff;
    return Math.max(0.05, e.height + (((seed / 32768) - 1) * ts.jitter));
  };
  const entryFor = (index) => {
    const layer = tilesetLayers[current];
    if (layer && layer.map.has(index)) return layer.map.get(index);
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
    group.userData.heroPos = { x: HERO.x, y: HERO.y };
    // Part 4 cut-away (mirrors DungeonLevel3DRenderer.isCutAway): walls on
    // the line camera->hero, in front of the hero, are built short in the
    // 'after' state and full height in the 'before' state.
    cutWalls = new Set();
    {
      const yawR = THREE.MathUtils.degToRad(yawStep * 45), tR = THREE.MathUtils.degToRad(tiltDeg);
      const camX = HERO.x + 0.5 + 16 * Math.cos(tR) * Math.sin(yawR);
      const camZ = HERO.y + 0.5 + 16 * Math.cos(tR) * Math.cos(yawR);
      const tx = HERO.x + 0.5, tz = HERO.y + 0.5;
      const dx = tx - camX, dz = tz - camZ, len2 = dx * dx + dz * dz;
      for (let y = 0; y < H; y++) for (let x = 0; x < W; x++) {
        const tt = len2 < 0.01 ? -1 : (((x + 0.5 - camX) * dx + (y + 0.5 - camZ) * dz) / len2);
        if (tt <= 0.02 || tt >= 0.98) continue;
        const px = camX + dx * tt, pz = camZ + dz * tt;
        if ((x + 0.5 - px) ** 2 + (y + 0.5 - pz) ** 2 < 0.75 * 0.75) cutWalls.add(x + ',' + y);
      }
    }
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
      let top = jitterFor(x, y, index, e);
      // cut-away: solid walls on the camera->hero line become 0.25 stubs
      if (cutMode === 'after' && e.look !== 'DOOR' && cutWalls.has(x + ',' + y)
          && (tileIndex(grid[y][x]) >= 48)) top = Math.min(top, 0.25);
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
    fogGroup.visible = document.getElementById('fog').checked || new URLSearchParams(location.search).get('fog') === '1';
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
    // hero-centred, like the game: turn steps swing the camera round the hero
    const heroTile = levelGroup && levelGroup.userData.heroPos ? levelGroup.userData.heroPos : { x: W / 2 - 0.5, y: H / 2 - 0.5 };
    const cx = heroTile.x + 0.5, cz = heroTile.y + 0.5;
    const t = THREE.MathUtils.degToRad(tiltDeg);
    const dist = 16;
    const yaw = THREE.MathUtils.degToRad(yawStep * 45);
    camera.position.set(cx + dist * Math.cos(t) * Math.sin(yaw), dist * Math.sin(t), cz + dist * Math.cos(t) * Math.cos(yaw));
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
    if (new URLSearchParams(location.search).get('fog') === '1') {
      document.getElementById('fog').checked = true;
      levelGroup.children.forEach(c => { if (c.userData && c.userData.isFog) c.visible = true; });
    }
    const dep = LEVELS[key].depth || [1, 25];
    if (!currentDepth || currentDepth < dep[0] || currentDepth > dep[1]) currentDepth = dep[0];
    const dsel = document.getElementById('depth');
    if (dsel) dsel.value = String(currentDepth);
    msg.textContent = LEVELS[key].label + ' · depth ' + currentDepth + ' of ' + dep[0] + '–' + dep[1] + ' · drawn from tiles3d.json · drag to orbit, buttons set the tilt preset.';
    document.title = 'Voxel Depths — 3D preview (' + LEVELS[key].label + ' depth ' + currentDepth + ')';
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

  const depthSel = document.getElementById('depth');
  if (depthSel) {
    depthSel.onchange = () => { currentDepth = parseInt(depthSel.value, 10) || currentDepth; showLevel(current); };
  }
  // tap-to-pick, preview only: raycast to the floor grid and report the tile,
  // exactly like the game resolves a tap to one cell (no aiming step added).
  canvas.addEventListener('pointerdown', (ev) => {
    const r = canvas.getBoundingClientRect();
    if (!r.width || !r.height) return;
    const ndc = new THREE.Vector2(((ev.clientX - r.left) / r.width) * 2 - 1, -(((ev.clientY - r.top) / r.height) * 2 - 1));
    const ray = new THREE.Raycaster();
    ray.setFromCamera(ndc, camera);
    const o = ray.ray.origin, d = ray.ray.direction;
    if (Math.abs(d.y) < 1e-6) return;
    const t = -o.y / d.y; if (t < 0) return;
    const tx = Math.floor(o.x + d.x * t), ty = Math.floor(o.z + d.z * t);
    const def = LEVELS[current];
    if (tx >= 0 && ty >= 0 && ty < def.grid.length && tx < def.grid[0].length) {
      msg.textContent = 'tap picked tile (' + tx + ', ' + ty + ') “' + def.grid[ty][tx] + '” — in the game this goes straight to the same select(cell) path.';
    }
  });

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


  // ---------- Part 3b demo panel ----------
  const ITEMS = { SWORD:112, SPEAR:106, WHIP:117, DAGGER:100, MAGES_STAFF:101, GREATSWORD:128, GREATAXE:131,
                  POTION:352, RING:224, SCROLL:304 };
  let demoGroup = null, demoMode = null, demoT = null;
  const params = new URLSearchParams(location.search);
  if (params.has('demo')) demoMode = params.get('demo');
  if (params.has('t')) demoT = parseFloat(params.get('t'));
  const itemsTexCache = new Map();
  async function itemMesh(index, hTiles) {
    // real icon art from items.png, aspect from the 16px cell
    let base = itemsTexCache.get('base');
    if (!base) { base = await loadTex('./assets/items.png'); base.magFilter = THREE.NearestFilter; base.minFilter = THREE.NearestFilter; base.colorSpace = THREE.SRGBColorSpace; itemsTexCache.set('base', base); }
    const tex = base.clone(); tex.needsUpdate = true;
    const col = index % 16, row = Math.floor(index / 16);
    tex.repeat.set(1/16, 1/32); tex.offset.set(col/16, 1 - (row+1)/32);
    const m = new THREE.Mesh(new THREE.PlaneGeometry(hTiles, hTiles),
      new THREE.MeshBasicMaterial({ map: tex, transparent: true, side: THREE.DoubleSide, alphaTest: 0.05 }));
    m.geometry.translate(0, hTiles/2, 0);
    m.userData.billboard = true;
    return m;
  }
  function sparkMesh(radius) {
    const c = document.createElement('canvas'); c.width = c.height = 64;
    const g = c.getContext('2d'); g.fillStyle = '#ffe27a';
    g.translate(32,32);
    for (let i=0;i<8;i++){ g.rotate(Math.PI/4); g.beginPath(); g.moveTo(-3,0); g.lineTo(0,-30); g.lineTo(3,0); g.fill(); }
    g.beginPath(); g.arc(0,0,9,0,7); g.fill();
    const tex = new THREE.CanvasTexture(c);
    const m = new THREE.Mesh(new THREE.PlaneGeometry(radius*2, radius*2),
      new THREE.MeshBasicMaterial({ map: tex, transparent: true, side: THREE.DoubleSide, depthWrite: false }));
    m.geometry.translate(0, 0, 0); m.userData.billboard = true; m.userData.spark = true;
    return m;
  }
  async function heroMesh(tx, ty) {
    const tex = await loadTex('./assets/warrior.png');
    tex.magFilter = THREE.NearestFilter; tex.minFilter = THREE.NearestFilter; tex.colorSpace = THREE.SRGBColorSpace;
    tex.repeat.set(12/64, 15/64); tex.offset.set(0, 1 - 2*15/64);
    const m = new THREE.Mesh(new THREE.PlaneGeometry(12/16*0.9, 15/16*0.9),
      new THREE.MeshBasicMaterial({ map: tex, transparent: true, side: THREE.DoubleSide, alphaTest: 0.05 }));
    m.geometry.translate(0, 15/16*0.45, 0); m.position.set(tx+.5, 0, ty+.5); m.userData.billboard = true;
    return m;
  }
  async function showDemo(mode) {
    demoMode = mode;
    document.querySelectorAll('#demoButtons button').forEach(b => b.classList.toggle('active', b.dataset.demo === mode));
    if (demoGroup) { scene.remove(demoGroup); demoGroup = null; }
    if (!mode) { document.getElementById('demoLabel').textContent = ''; return; }
    demoGroup = new THREE.Group(); scene.add(demoGroup);
    const HX = 7, HY = 4; // hero tile in the demo arena (open floor mid-room)
    if (mode === 'floor') {
      const row = [ ['SWORD',1.05,.06], ['SPEAR',1.10,.06], ['MAGES_STAFF',1.05,.06], ['WHIP',1.05,.06],
                    ['POTION',0.42,.03], ['SCROLL',0.40,.03], ['RING',0.36,.03] ];
      for (let i=0;i<row.length;i++){ const [n,h,lift] = row[i];
        const m = await itemMesh(ITEMS[n], h); m.position.set(HX-3+i+.5, lift, HY+.5); demoGroup.add(m); }
      document.getElementById('demoLabel').textContent = 'floor items: sword/spear/staff/whip tall, potion/scroll/ring low';
    } else if (mode === 'swing') {
      const hero = await heroMesh(HX, HY); demoGroup.add(hero);
      const blade = await itemMesh(ITEMS.SWORD, 0.95); blade.userData.held = true; demoGroup.add(blade);
      const mob = await heroMesh(HX+1, HY); mob.material.color.set(0xbb6655); demoGroup.add(mob); demoGroup.userData.mob = mob;
      const spark = sparkMesh(0.65); demoGroup.add(spark); demoGroup.userData.spark = spark;
      document.getElementById('demoLabel').textContent = 'melee swing: sword in hand, east, spark on target';
    } else if (mode === 'thrown') {
      const hero = await heroMesh(HX, HY); demoGroup.add(hero);
      const spear = await itemMesh(ITEMS.SPEAR, 1.05); demoGroup.add(spear); demoGroup.userData.thrown = spear;
      const spark = sparkMesh(0.55); spark.position.set(HX+3+.5, 0.55, HY+.5); demoGroup.add(spark); demoGroup.userData.landSpark = spark;
      document.getElementById('demoLabel').textContent = 'thrown spear: mid-flight hero → target (east), spinning';
    } else if (mode === 'wand') {
      const hero = await heroMesh(HX, HY+2); demoGroup.add(hero);
      const staff = await itemMesh(ITEMS.MAGES_STAFF, 0.9); staff.position.set(HX+.5, 0.5, HY+2+.5); demoGroup.add(staff);
      // beam north: long thin card on the ground plane, from hero toward -z (north)
      const beam = new THREE.Mesh(new THREE.PlaneGeometry(0.28, 3),
        new THREE.MeshBasicMaterial({ color: 0x66ccff, transparent: true, opacity: 0.85, side: THREE.DoubleSide }));
      beam.rotation.x = -Math.PI/2; beam.position.set(HX+.6, 0.55, HY+2+.5-1.5); demoGroup.add(beam);
      const bolt = sparkMesh(0.35); bolt.position.set(HX+.6, 0.55, HY+.5); demoGroup.add(bolt); demoGroup.userData.bolt = bolt;
      const burst = sparkMesh(0.7); burst.position.set(HX+.6, 0.55, HY+.5); demoGroup.add(burst); demoGroup.userData.burst = burst;
      document.getElementById('demoLabel').textContent = 'wand bolt north: beam keeps world direction (draws north)';
    } else if (mode === 'classes') {
      const cases = [ ['DAGGER',0.9], ['SPEAR',1.05], ['WHIP',1.05], ['GREATAXE',1.0], ['MAGES_STAFF',0.9] ];
      for (let i=0;i<cases.length;i++){ const hero = await heroMesh(HX-2+i*1.4, HY);
        const held = await itemMesh(ITEMS[cases[i][0]], cases[i][1]); held.userData.held = true; held.userData.slot = i;
        demoGroup.add(hero); demoGroup.add(held); }
      document.getElementById('demoLabel').textContent = 'weapon classes: dagger · spear · whip · greataxe · wand (held, facing camera)';
      demoGroup.userData.classes = true;
    }
    // focus camera on the demo area
    const t = tiltDeg * Math.PI/180, dist = 8;
    camera.position.set(HX+.5, dist*Math.sin(t), HY+.5 + dist*Math.cos(t)); camera.lookAt(HX+.5, 0.4, HY+.5);
    controls.target.set(HX+.5, 0.4, HY+.5);
  }
  const demoDiv = document.getElementById('demoButtons');
  if (demoDiv) for (const [mode,label] of [['floor','Floor items'],['swing','Weapon swing'],['thrown','Thrown weapon'],['wand','Wand bolt'],['classes','Weapon classes']]) {
    const b = document.createElement('button'); b.textContent = label; b.dataset.demo = mode;
    b.onclick = () => showDemo(mode === demoMode ? null : mode); demoDiv.appendChild(b);
  }
  function animateDemo(now) {
    if (!demoGroup) return;
    const t = demoT !== null ? demoT : (now/1400) % 1; // 1.4s loop, or frozen ?t=
    const HX = 7, HY = 4;
    demoGroup.traverse(o => { if (o.userData.billboard) {
      const dx = o.position.x - camera.position.x, dz = o.position.z - camera.position.z;
      o.rotation.y = Math.atan2(dx, dz); }});
    const held = demoGroup.children.find(c => c.userData.held && c.userData.slot === undefined);
    if (held && demoMode === 'swing') {
      // real 15fps frames mapped to lean/reach: wind-up, swing, strike, back
      const frames = [ [-18,.10,.50], [10,.28,.58], [32,.48,.62], [46,.62,.60] ];
      const fi = Math.min(3, Math.floor(t*4)), f = frames[fi];
      const dx = 1, dz = 0;
      held.position.set(HX+.5 + dx*f[1]*.5 - dz*.22, f[2], HY+.5 + dz*f[1]*.5 + dx*.22);
      held.rotation.y += f[0]*Math.PI/180 * 0.55;
      const sp = demoGroup.userData.spark;
      sp.position.set(HX+1+.5, .55, HY+.5); sp.visible = fi >= 2;
      const mob = demoGroup.userData.mob; if (mob) mob.material.color.set(fi>=2 ? 0xffffff : 0xbb6655);
    }
    if (demoGroup.userData.thrown) {
      const th = demoGroup.userData.thrown, p = t;
      th.position.set(HX+.5 + 3*p, .55, HY+.5);
      th.rotation.z = p * Math.PI * 4; // two full spins hero -> target
      demoGroup.userData.landSpark.visible = p > 0.92;
    }
    if (demoGroup.userData.bolt) {
      const hz = HY+2+.5 - 2.6*t;
      demoGroup.userData.bolt.position.z = hz; demoGroup.userData.burst.position.z = HY+.5;
      demoGroup.userData.burst.visible = t > 0.85;
    }
    if (demoGroup.userData.classes) {
      demoGroup.children.forEach(c => { if (c.userData.held) {
        const i = c.userData.slot, hx = HX-2+i*1.4;
        c.position.set(hx+.5+.3, .55, HY+.5+.15); }});
    }
  }

  // Part 4 turn buttons: eight steps, like the game's small arrow buttons.
  const turnDiv = document.getElementById('turnButtons');
  if (turnDiv) {
    for (let i = 0; i < 8; i++) {
      const b = document.createElement('button');
      b.textContent = (i * 45) + '°';
      b.dataset.yaw = String(i);
      if (i === yawStep) b.classList.add('active');
      b.onclick = () => {
        yawStep = i;
        turnDiv.querySelectorAll('button').forEach(x => x.classList.toggle('active', x === b));
        const lab0 = document.getElementById('turnLabel');
        if (lab0) lab0.textContent = 'step ' + yawStep + ' · ' + (yawStep * 45) + '° · hero centred, tap picking unchanged';
        showLevel(current);
      };
      turnDiv.appendChild(b);
    }
    const lab = document.getElementById('turnLabel');
    if (lab) lab.textContent = 'step ' + yawStep + ' · ' + (yawStep * 45) + '° · hero centred, tap picking unchanged';
  }
  if (params0.get('cut')) document.getElementById('turnLabel').textContent += ' · cut-away: ' + cutMode;

  window.__p5 = { scene, camera, renderer, getLevel: () => levelGroup };
  await showLevel(current);
  if (demoMode) showDemo(demoMode);

  const flat = new THREE.Vector3();
  const frameSamples = []; let frameCounter = 0;
  renderer.setAnimationLoop(() => {
    for (const m of cutouts) {
      flat.set(m.position.x - camera.position.x, 0, m.position.z - camera.position.z);
      m.rotation.y = Math.atan2(flat.x, flat.z);
      //Part 5: at the flat tilt, lie cutouts down (mirrors addCutout flatCards)
      if (tiltDeg >= 89.9) { m.rotation.x = -Math.PI / 2; m.position.y = 0.06; }
      else { m.rotation.x = 0; m.position.y = 0; }
    }
    animateDemo(performance.now());
    controls.update();
    const _t0 = performance.now();
    renderer.render(scene, camera);
    //Part 5 frame meter (preview proxy): rolling average sample count
    frameSamples.push(performance.now() - _t0);
    if (frameSamples.length > 90) frameSamples.shift();
    if (frameCounter++ % 30 === 0) {
      const el = document.getElementById('frameStats');
      if (el && frameSamples.length) {
        const avg = frameSamples.reduce((a,b)=>a+b,0)/frameSamples.length;
        el.textContent = 'frame render: ' + avg.toFixed(2) + ' ms avg (' + frameSamples.length + ' frames, JS render call only)';
      }
    }
  });
}

main().catch((e) => { msg.textContent = 'error: ' + e.message + ' — serve this folder over http (python3 -m http.server), not file://'; console.error(e); });
