# HÉCATE PET — CC0 asset import and use

## Verified upstream source

The selected files come from [Tiddybub/2d-assets](https://github.com/Tiddybub/2d-assets), pinned to commit `e0cbe0d995554a490d4c182fe9beb8769ffbb606`. Its catalog states that the collection is CC0. Before selecting a pack, this project also checked that pack's own `License.txt` and `SOURCE.md`; those original files are retained beside imported files.

## Selected packs

| Pack | Upstream folder | Files listed by source | Planned HÉCATE use |
|---|---|---:|---|
| Kenney Monster Builder | `characters/monster-builder-pack` | 365 | Creature part library and sprite atlas |
| Kenney Tiny Dungeon | `fantasy/tiny-dungeon` | 140 | Ruins, caves, dungeon tilemaps |
| Kenney Particle Pack | `effects/particle-pack` | 195 | Magic, impact, fire and energy VFX |
| Kenney Foliage Sprites | `effects/foliage-sprites` | 105 | Island vegetation and environment props |
| Kenney Fantasy UI Borders | `ui/fantasy-ui-borders` | 284 | Frames, panels and decorative UI borders |
| Kenney UI Pack | `ui/ui-pack` | 1,313 | HUD and controls; importer takes Blue/Grey PNG variants only |
| Kenney Roguelike/RPG Pack | `ui/roguelike-rpg-pack` | 9 | Fantasy props and dungeon spritesheet |
| Kenney Roguelike Caves & Dungeons | `fantasy/roguelike-caves-dungeons` | 6 | Cave and dungeon spritesheet |

Each selected pack has its own CC0 declaration in the original `License.txt`; the upstream `SOURCE.md` records Kenney as the creator and links to the original asset page. Credit is not mandatory under these pack licenses, but keeping source metadata is useful for project maintenance.

## Import

The repository includes `scripts/import-cc0-assets.sh`. It performs a shallow fetch of the pinned upstream commit, sparse-checks out only the eight selected folders, verifies that each pack has both license/source files, and copies a curated subset into. It also generates a `SHA256SUMS.txt` inventory for every imported file:

`app/src/main/assets/third_party/cc0/`

Run from the HÉCATE PET repository root:

```bash
bash projects/games/hecate-pet/scripts/import-cc0-assets.sh
```

On Termux, install Git first if necessary:

```bash
pkg install git
```

The importer is intentionally repeatable and uses local Android assets, not a runtime CDN. It does not modify gameplay code or download assets during gameplay.

## Animated character and prop packs selected for manual import

These four SpriteCanvas packs are especially suitable for turning the current vector-only creature portraits into real animated game characters. Their original itch.io pages declare CC0 1.0 and commercial use. They are inventoried but not in the automated GitHub mirror importer because the downloads are hosted behind itch.io's download flow; on import, keep each archive's `LICENSE.txt`, `README` and atlas JSON.

| Pack | Contents | Planned HÉCATE use |
|---|---|---|
| [Fantasy Monster Sprites](https://spritecanvas.itch.io/free-cc0-monster-sprites) | 4 monsters; idle, walk, attack, hurt, death | First real pet/boss animation set |
| [Fantasy Sprite Sheets](https://spritecanvas.itch.io/free-cc0-fantasy-sprite-sheets) | 6 characters + 16 effects | PvP fighters, slash, hit, heal, shield, poison, teleport |
| [Animated Fantasy Props](https://spritecanvas.itch.io/free-cc0-animated-props) | 8 animated props | Treasure, coins, torch, campfire, potion, crystal, lantern, banner |
| [2D & Pixel Character Packs](https://spritecanvas.itch.io/free-cc0-2d-and-pixel-character-packs) | 10 character/boss packs with PNG sheets and JSON atlases | Expand the creature and boss roster |

The SpriteCanvas packs disclose AI-assisted production. That does not change the stated CC0 terms, but HÉCATE should keep creator/source metadata and use the exact archive license as the release record.

## Audio sources selected for the next import pass

These original source pages explicitly identify CC0. They are inventoried but are **not downloaded or included by the current importer**:

| Pack | Declared files | Intended use |
|---|---:|---|
| [Kenney RPG Audio](https://kenney.nl/assets/rpg-audio) | 50 | Footsteps, weapon sounds and interaction Foley |
| [Kenney Impact Sounds](https://kenney.nl/assets/impact-sounds) | 130 | Battle impacts, hits and breakables |
| [Kenney Interface Sounds](https://kenney.nl/assets/interface-sounds) | 100 | Buttons, menus and notifications |
| [First Light Particles — Yoiyami](https://opengameart.org/node/182244) | 1 | Calm sanctuary, title screen and story ambience |

Before importing audio, inspect the downloaded archive's included license and formats, normalize loudness, convert long WAV files to efficient OGG where appropriate, and add an in-game volume/mute setting. Do not ship the 25 MB source WAV unchanged without checking Android package size.

## Runtime integration plan

1. Build a Compose asset catalog that resolves only known local asset paths.
2. Use the monster-builder atlas/parts as a new creature-art layer, preserving current vector portraits as a fallback until the assembled portraits are visually checked.
3. Use transparent particle images for battle hit, heal, shield, summon and evolution effects; cap particle count and animation frame work for Android performance.
4. Use the foliage and dungeon tiles as island/ruin scene props. Keep each island palette in HÉCATE's black, violet and antique-gold art direction.
5. Apply fantasy borders selectively to rarity frames, panels and major buttons; do not make every screen ornate or reduce text contrast.
6. Keep all original license and source files in the packaged project. Do not strip creator/license metadata.

## Important status boundary

This commit adds a pinned import script and a verified source inventory. It does **not** mean the binary PNG files have already been imported, wired into Compose, or tested on a device. After running the importer, verify the generated asset directory, `SHA256SUMS.txt`, image dimensions, APK size, memory use, and visual rendering before marking any pack as integrated.
