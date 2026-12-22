#!/usr/bin/env bash
set -euo pipefail

# Imports only individually licensed CC0 packs, pinned to an immutable upstream commit.
# Run from any directory: bash projects/games/hecate-pet/scripts/import-cc0-assets.sh

PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
APP_ASSETS_DIR="$PROJECT_ROOT/app/src/main/assets/third_party/cc0"
UPSTREAM_URL="https://github.com/Tiddybub/2d-assets.git"
UPSTREAM_COMMIT="e0cbe0d995554a490d4c182fe9beb8769ffbb606"
TMP_DIR="$(mktemp -d)"
trap 'rm -rf "$TMP_DIR"' EXIT

if ! command -v git >/dev/null 2>&1; then
  echo "ERROR: Git is required. Install it first (Termux: pkg install git)." >&2
  exit 1
fi
if ! command -v sha256sum >/dev/null 2>&1; then
  echo "ERROR: sha256sum is required. Install it first (Termux: pkg install coreutils)." >&2
  exit 1
fi

mkdir -p "$APP_ASSETS_DIR"
git -C "$TMP_DIR" init -q upstream
git -C "$TMP_DIR/upstream" remote add origin "$UPSTREAM_URL"
git -C "$TMP_DIR/upstream" fetch --quiet --depth 1 origin "$UPSTREAM_COMMIT"
git -C "$TMP_DIR/upstream" sparse-checkout init --cone
git -C "$TMP_DIR/upstream" sparse-checkout set \
  characters/monster-builder-pack \
  fantasy/tiny-dungeon \
  effects/particle-pack \
  effects/foliage-sprites \
  ui/fantasy-ui-borders \
  ui/ui-pack \
  ui/roguelike-rpg-pack \
  fantasy/roguelike-caves-dungeons
git -C "$TMP_DIR/upstream" checkout --quiet --detach "$UPSTREAM_COMMIT"

copy_pack() {
  local pack_id="$1"
  local source_dir="$2"
  local destination="$APP_ASSETS_DIR/$pack_id"
  if [[ ! -f "$TMP_DIR/upstream/$source_dir/License.txt" || ! -f "$TMP_DIR/upstream/$source_dir/SOURCE.md" ]]; then
    echo "ERROR: Missing license/source metadata for $pack_id; refusing import." >&2
    exit 2
  fi
  mkdir -p "$destination"
  cp -a "$TMP_DIR/upstream/$source_dir/License.txt" "$destination/"
  cp -a "$TMP_DIR/upstream/$source_dir/SOURCE.md" "$destination/"
}

copy_pack "kenney-monster-builder" "characters/monster-builder-pack"
mkdir -p "$APP_ASSETS_DIR/kenney-monster-builder/PNG" "$APP_ASSETS_DIR/kenney-monster-builder/Spritesheet"
cp -a "$TMP_DIR/upstream/characters/monster-builder-pack/PNG/Default" "$APP_ASSETS_DIR/kenney-monster-builder/PNG/"
cp -a "$TMP_DIR/upstream/characters/monster-builder-pack/Spritesheet/spritesheet_default.png" "$APP_ASSETS_DIR/kenney-monster-builder/Spritesheet/"
cp -a "$TMP_DIR/upstream/characters/monster-builder-pack/Spritesheet/spritesheet_default.xml" "$APP_ASSETS_DIR/kenney-monster-builder/Spritesheet/"

copy_pack "kenney-tiny-dungeon" "fantasy/tiny-dungeon"
mkdir -p "$APP_ASSETS_DIR/kenney-tiny-dungeon/Tilemap" "$APP_ASSETS_DIR/kenney-tiny-dungeon/Tiles"
cp -a "$TMP_DIR/upstream/fantasy/tiny-dungeon/Tilemap/tilemap_packed.png" "$APP_ASSETS_DIR/kenney-tiny-dungeon/Tilemap/"
cp -a "$TMP_DIR/upstream/fantasy/tiny-dungeon/Tiles/." "$APP_ASSETS_DIR/kenney-tiny-dungeon/Tiles/"

copy_pack "kenney-particle-pack" "effects/particle-pack"
mkdir -p "$APP_ASSETS_DIR/kenney-particle-pack/PNG"
cp -a "$TMP_DIR/upstream/effects/particle-pack/PNG (Transparent)" "$APP_ASSETS_DIR/kenney-particle-pack/PNG/"

copy_pack "kenney-foliage-sprites" "effects/foliage-sprites"
mkdir -p "$APP_ASSETS_DIR/kenney-foliage-sprites/PNG"
cp -a "$TMP_DIR/upstream/effects/foliage-sprites/PNG/Shaded" "$APP_ASSETS_DIR/kenney-foliage-sprites/PNG/"

copy_pack "kenney-fantasy-ui-borders" "ui/fantasy-ui-borders"
mkdir -p "$APP_ASSETS_DIR/kenney-fantasy-ui-borders/PNG"
cp -a "$TMP_DIR/upstream/ui/fantasy-ui-borders/PNG/Default" "$APP_ASSETS_DIR/kenney-fantasy-ui-borders/PNG/"
cp -a "$TMP_DIR/upstream/ui/fantasy-ui-borders/PNG/Double" "$APP_ASSETS_DIR/kenney-fantasy-ui-borders/PNG/"

copy_pack "kenney-ui-pack" "ui/ui-pack"
mkdir -p "$APP_ASSETS_DIR/kenney-ui-pack/PNG"
cp -a "$TMP_DIR/upstream/ui/ui-pack/PNG/Blue" "$APP_ASSETS_DIR/kenney-ui-pack/PNG/"
cp -a "$TMP_DIR/upstream/ui/ui-pack/PNG/Grey" "$APP_ASSETS_DIR/kenney-ui-pack/PNG/"

copy_pack "kenney-roguelike-rpg-pack" "ui/roguelike-rpg-pack"
mkdir -p "$APP_ASSETS_DIR/kenney-roguelike-rpg-pack/Spritesheet"
cp -a "$TMP_DIR/upstream/ui/roguelike-rpg-pack/Spritesheet/roguelikeSheet_transparent.png" "$APP_ASSETS_DIR/kenney-roguelike-rpg-pack/Spritesheet/"
cp -a "$TMP_DIR/upstream/ui/roguelike-rpg-pack/Spritesheet/spritesheetInfo.txt" "$APP_ASSETS_DIR/kenney-roguelike-rpg-pack/Spritesheet/"

copy_pack "kenney-roguelike-caves-dungeons" "fantasy/roguelike-caves-dungeons"
mkdir -p "$APP_ASSETS_DIR/kenney-roguelike-caves-dungeons/Spritesheet"
cp -a "$TMP_DIR/upstream/fantasy/roguelike-caves-dungeons/Spritesheet/roguelikeDungeon_transparent.png" "$APP_ASSETS_DIR/kenney-roguelike-caves-dungeons/Spritesheet/"
cp -a "$TMP_DIR/upstream/fantasy/roguelike-caves-dungeons/Spritesheet/spritesheetInfo.txt" "$APP_ASSETS_DIR/kenney-roguelike-caves-dungeons/Spritesheet/"

cat > "$APP_ASSETS_DIR/IMPORT-METADATA.txt" <<META
HÉCATE PET - third-party CC0 asset import
Repository: https://github.com/Tiddybub/2d-assets
Pinned commit: $UPSTREAM_COMMIT
Imported packs: Kenney Monster Builder, Tiny Dungeon, Particle Pack, Foliage Sprites, Fantasy UI Borders, UI Pack, Roguelike/RPG Pack, Roguelike Caves & Dungeons
Every imported pack retains its original License.txt and SOURCE.md.
META

(
  cd "$APP_ASSETS_DIR"
  find . -type f ! -name "SHA256SUMS.txt" -print0 | sort -z | xargs -0 sha256sum > SHA256SUMS.txt
)

echo "CC0 assets imported to: $APP_ASSETS_DIR"
echo "SHA256SUMS.txt generated. Review retained License.txt and SOURCE.md files before release."
