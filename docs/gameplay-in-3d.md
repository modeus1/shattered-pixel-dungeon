# Gameplay in 3D — design notes (ideas only)

How the player interacts with the world in the 3D view while the experience
stays as close to the original game as possible. This file is design
recommendations only; it contains no gameplay changes. The 2D view remains
the default and keeps working at all times.

**Binding rule from the owner:**

> "aiming must work the same as the original game - the player still taps a tile and the game decides what that means."

No new aiming step, and no confirm button the 2D game does not have. The
3D work is only to make a tap land on the tile the player meant. Every
recommendation below follows from that rule.

---

## 1. How a tap becomes a tile

**Recommendation:** Cast the tap as a ray from the 3D camera, intersect it
with the floor plane, and snap the hit point to the nearest tile centre.
Wall tops resolve to the near-side tile. The whole tile — top face, sides,
and the strip of floor the player can see in front of it — is tappable, not
just the visible top face.

**Reason:** This is the owner's rule made literal. In 2D the game already
turns a tap into a tile and then decides what that tile means (move, attack,
inspect, throw target, …). The 3D view changes only the picking geometry.
Snapping to the nearest centre forgives imprecise thumbs, and resolving
wall tops to the near-side tile matches what the player sees: when they tap
the front face of a wall, they mean the tile in front of it, not the tile
behind. Keep the existing range, line-of-sight, and valid-target checks
exactly as they are — 3D picking must never widen or narrow who you can
target, only make the intended tile easier to hit.

## 2. Fixed vs player-rotated camera, and walls hiding the room

**Recommendation:** Fixed heading (camera always south of the hero, looking
north) with the tilt presets, a high default tilt (60°), per-level default
tilt, and cut-away walls: a wall tile that would hide the hero's tile or a
tile behind it is clipped or faded. Player rotation, if added at all, comes
later and only in fixed 45° steps with the same cut-away rule.

**Reason:** A freely rotating camera fights a grid roguelike's muscle
memory — "up" on screen must always mean north. The 60° default keeps most
of every room readable from one heading, which is the single biggest
legibility win for the least input change. Cut-away walls are cheaper than
rotation and solve the actual problem (the south wall hiding the room
behind the hero). A per-level default lets tight rooms open wider and tall
rooms open flatter, without asking the player to think about the camera.

## 3. What to draw outside the hero's field of view

**Recommendation:** Black void outside the hero's field of view, and dimmed
memory inside mapped-but-unseen tiles. Nothing else.

**Reason:** Fog of war is information, not decoration. The 2D game already
answers this question (black for unseen, dim for remembered), and carrying
the same answer into 3D keeps scouting, memorised layouts, and "is that
room cleared?" readable at a glance. Drawing unvisited 3D geometry "for
looks" would leak information the 2D game never gives and change stealth
and planning decisions. The cheapest correct version is a per-tile tint
driven by the existing FOV/visited/mapped arrays.

## 4. Screen-space effects on a rotating camera

**Recommendation:** Keep all feedback in screen space: floating text,
health bars, damage numbers, target markers, the log, and the toolbar stay
exactly where and how they are in 2D. Only world-anchored hints (a
highlight ring under a valid target) may live in 3D, and they must snap to
tile centres.

**Reason:** These cues are how a roguelike player reads danger and result;
re-projecting them through a rotating camera would move them every frame
and make combat feedback blurry. Screen-space feedback is also rotation-
and tilt-proof by construction, so it survives any camera change for free.
The one world-anchored cue worth having is the valid-target highlight,
because it teaches the tap rule ("this tile is what you'll hit") in the
world the tap lands in.

## 5. Monster and item cut-outs: billboards vs 4 directions, height cap

**Recommendation:** Flat cut-outs (billboards) that yaw to face the camera,
using the sprite rows the sheets already have, with a hard height cap
(about 1.6 tiles) so a tall sprite can never hide the tile behind it.

**Reason:** Billboards are the cheapest honest option: the existing art
stays intact, animation keeps working, and a cut-out always reads as "an
actor on this tile" from any allowed tilt. Swapping to four directional
rows buys a small facing cue but costs art and logic, and at the high
default tilt the facing difference is barely visible. The height cap is
the gameplay rule, not a style choice: a sprite that covers the tile
behind it hides a threat or a trap, which in this game is information the
player is owed. Tall sprites scale down; none stretch.

## 6. What 3D makes worse — honestly, with the cheapest mitigation

- **Tap precision at low tilts.** At 15° tiles compress into thin strips
  and taps land on the wrong tile more often.
  *Mitigation:* snap to the nearest tile centre (Section 1) and keep the
  high default tilt; low tilts are a deliberate trade-off, not the default.
- **Walls hide rooms.** A south wall can occlude the hero and everything
  behind it.
  *Mitigation:* cut-away/faded occluding walls (Section 2) — cheaper than
  rotation and fixes the exact case that hurts.
- **Less of the level on screen.** Perspective foreshortening shows fewer
  tiles than the flat 2D view at the same zoom.
  *Mitigation:* start zoomed out a little further in 3D and let the
  existing zoom settings apply unchanged.
- **Distance judgement.** Depth compresses, so "how far is that trap?"
  gets harder at low tilts.
  *Mitigation:* keep the visual-grid option working in 3D; it is the
  cheapest distance reference and already exists.
- **Orientation.** Players used to "up is north" can get lost if the
  heading ever changes.
  *Mitigation:* fixed heading by default (Section 2); any future rotation
  in 45° steps, never free rotation.
- **Performance on low-end phones.** A real 3D pass costs more than the
  2D pass.
  *Mitigation:* the 3D view is opt-in and the 2D view remains the default;
  if 3D ever misbehaves, the toggle is one checkbox away and play never
  blocks on it.

---

*Status: design notes only. Parts implemented so far are in `FORK.md`.*
