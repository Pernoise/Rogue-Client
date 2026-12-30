#!/usr/bin/env bash
# Builds the HUD mod and swaps it into the launcher's default modpack for Minecraft 1.21.11.
#   ./tools/install-into-pack.sh            -> dry run: shows exactly what would change, changes nothing
#   ./tools/install-into-pack.sh --apply    -> builds, copies the jar, removes the replaced HUD mods (git rm)
#
# Replaced mods (their features are now built in): HUD Manager, Simple HUD Enhanced, Uku's Armor HUD, Inventory HUD+.
# NOT touched: Crosshair Addons. Our Crosshair module replaces the vanilla crosshair only while it is enabled
# (it is off by default), so the two can coexist; remove it yourself if you want ours to be the only one.
# NOTE: never put hud.json into the pack's config/ folder - the launcher overwrites config/ on every launch
# and would reset every player's HUD settings.
set -euo pipefail
cd "$(dirname "$0")/.."
MC=1.21.11
PACK="../src/main/resources/defaultmodpack/$MC/mods"
OLD_JARS=("hudmanager-*" "simple-hud-enhanced*" "ukus-armor-hud-*" "inventoryhud.fabric*")
OLD_INDEX=("hud-manager.pw.toml" "simple-hud-enhanced.pw.toml" "ukus-armor-hud.pw.toml" "inventoryhudplus.pw.toml")
APPLY=0; [[ "${1:-}" == "--apply" ]] && APPLY=1

[[ -d "$PACK" ]] || { echo "Pack folder not found: $PACK (run this from the rogue-hud folder inside the repo)"; exit 1; }

echo "== Would remove from the pack:"
for pat in "${OLD_JARS[@]}"; do for f in $PACK/$pat; do [[ -e "$f" ]] && echo "   $f"; done; done
for f in "${OLD_INDEX[@]}"; do [[ -e "$PACK/.index/$f" ]] && echo "   $PACK/.index/$f"; done
echo "== Would add: build/libs/RogueClient-HUD-*+mc$MC.jar"

if [[ $APPLY -eq 0 ]]; then echo; echo "Dry run only. Re-run with --apply to do it."; exit 0; fi

./gradlew build
JAR=$(ls build/libs/RogueClient-HUD-*+mc$MC.jar | grep -v sources | head -1)
for pat in "${OLD_JARS[@]}"; do for f in $PACK/$pat; do [[ -e "$f" ]] && git rm -q "$f"; done; done
for f in "${OLD_INDEX[@]}"; do [[ -e "$PACK/.index/$f" ]] && git rm -q "$PACK/.index/$f"; done
rm -f $PACK/RogueClient-HUD-*.jar   # replace any older build of ourselves
cp "$JAR" "$PACK/"
git add "$PACK/$(basename "$JAR")"
echo "Done. Review with 'git status', then commit."
