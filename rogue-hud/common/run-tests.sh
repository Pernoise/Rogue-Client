#!/usr/bin/env bash
# Compiles the shared core as JAVA 8 (so it is guaranteed to run on Minecraft 1.8.9) and runs every offline test.
# Needs: a JDK (javac) and Gson on the classpath. Usage:  ./common/run-tests.sh [path/to/gson.jar]
set -euo pipefail
cd "$(dirname "$0")/.."
GSON="${1:-/usr/share/java/gson.jar}"
[[ -f "$GSON" ]] || GSON=$(find ~/.gradle -name 'gson-2*.jar' 2>/dev/null | grep -v sources | head -1)
[[ -f "$GSON" ]] || { echo "gson jar not found; pass its path as the first argument"; exit 1; }
OUT=$(mktemp -d)
javac --release 8 -Xlint:-options -Xlint:-deprecation -cp "$GSON" -d "$OUT/main" $(find common/src/main/java -name '*.java')
javac -Xlint:-options -cp "$OUT/main:$GSON" -d "$OUT/tests" common/tests/*.java
total=0; failed=0
for t in CoreSmokeTest ConfigSmokeTest MenuSmokeTest ModulesSmokeTest TitleSmokeTest; do
  out=$(java -cp "$OUT/tests:$OUT/main:$GSON" "$t" 2>&1 || true)
  p=$(grep -cE '^PASS' <<<"$out" || true); f=$(grep -cE '^FAIL|Exception' <<<"$out" || true)
  total=$((total+p)); failed=$((failed+f)); echo "$t: $p passed, $f failed"
  [[ $f -gt 0 ]] && grep -E '^FAIL|Exception' <<<"$out"
done
echo "TOTAL: $total passed, $failed failed"; [[ $failed -eq 0 ]]
