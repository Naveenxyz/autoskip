#!/bin/bash
# Runs the unit test and builds build/autoskip.apk and build/testplayer.apk. No Gradle needed.
# "./build.sh release" makes them non-debuggable. Updates must be signed with the same debug.keystore, so back it up.
set -euo pipefail
cd "$(dirname "$0")"
export JAVA_HOME="${JAVA_HOME:-/opt/homebrew/opt/openjdk@17}"
export PATH="$JAVA_HOME/bin:$PATH"
SDK="${ANDROID_HOME:-/opt/homebrew/share/android-commandlinetools}"
BT="$SDK/build-tools/34.0.0"; JAR="$SDK/platforms/android-34/android.jar"
mkdir -p build
DEBUG=--debug-mode; [ "${1:-}" != release ] || DEBUG=
[ -f debug.keystore ] || keytool -genkeypair -keystore debug.keystore -storepass android -keypass android \
  -alias debug -dname CN=AutoSkip -keyalg RSA -validity 10000 2>/dev/null

apk() { # source dir, output name
  local out="build/$2"; mkdir -p "$out/classes" "$out/dex" "$out/gen"
  local res=()
  if [ -d "$1/res" ]; then "$BT/aapt2" compile --dir "$1/res" -o "$out/res.zip"; res=("$out/res.zip"); fi
  "$BT/aapt2" link -I "$JAR" --manifest "$1/AndroidManifest.xml" $DEBUG --java "$out/gen" -o "$out/raw.apk" ${res[@]+"${res[@]}"}
  javac -nowarn -Xlint:-options -source 11 -target 11 -classpath "$JAR" -d "$out/classes" $(find "$1/src" "$out/gen" -name '*.java')
  "$BT/d8" --min-api 26 --lib "$JAR" --output "$out/dex" $(find "$out/classes" -name '*.class')
  (cd "$out/dex" && zip -q ../raw.apk classes.dex)
  "$BT/zipalign" -f 4 "$out/raw.apk" "$out/aligned.apk"
  "$BT/apksigner" sign --ks debug.keystore --ks-pass pass:android --out "build/$2.apk" "$out/aligned.apk"
  echo "built build/$2.apk"
}
unit() { mkdir -p build/test; javac -d build/test app/src/dev/autoskip/Rules.java test/dev/autoskip/RulesTest.java; java -cp build/test dev.autoskip.RulesTest; }

unit & a=$!; apk app autoskip & b=$!; apk testplayer testplayer & c=$!
rc=0; for p in $a $b $c; do wait $p || rc=1; done; exit $rc
