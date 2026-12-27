#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${JAVA_HOME:?JAVA_HOME required (JDK 17)}"
: "${ANDROID_SDK:?ANDROID_SDK required (platforms;android-34 + build-tools;34.0.0)}"
BT="$ANDROID_SDK/build-tools/34.0.0"
AJAR="$ANDROID_SDK/platforms/android-34/android.jar"
OUT=build
rm -rf "$OUT"
mkdir -p "$OUT/classes" "$OUT/dex"
export PATH="$JAVA_HOME/bin:$PATH"
javac -encoding UTF-8 -cp "$AJAR" -d "$OUT/classes" $(find src -name '*.java')
"$BT/d8" --lib "$AJAR" --min-api 21 --output "$OUT/dex" $(find "$OUT/classes" -name '*.class')
"$BT/aapt2" link -o "$OUT/base.apk" -I "$AJAR" --manifest AndroidManifest.xml \
  --min-sdk-version 21 --target-sdk-version 34 --version-code 1 --version-name 1.0
python3 -c "import zipfile; z=zipfile.ZipFile('$OUT/base.apk','a'); z.write('$OUT/dex/classes.dex','classes.dex'); z.close()"
keytool -genkeypair -keystore "$OUT/debug.keystore" -alias androiddebugkey \
  -storepass android -keypass android -dname "CN=Android Debug,O=Android,C=US" \
  -keyalg RSA -keysize 2048 -validity 10000
"$BT/zipalign" -f 4 "$OUT/base.apk" "$OUT/aligned.apk"
"$BT/apksigner" sign --ks "$OUT/debug.keystore" --ks-pass pass:android --key-pass pass:android \
  --out KARANLIK-EV-v1.apk "$OUT/aligned.apk"
"$BT/apksigner" verify KARANLIK-EV-v1.apk
echo "APK: $(pwd)/KARANLIK-EV-v1.apk"
