#!/bin/sh
# Builds dist/YearLeft.apk without Gradle.
# Needs: JDK 17+, aapt, zipalign, apksigner, d8 or dalvik-exchange, and openssl.
# ANDROID_JAR  android.jar of API 31 or newer (to compile the Java)
# RES_JAR      android.jar aapt reads (defaults to ANDROID_JAR)
# KEY_DIR      where the signing key lives (defaults to ./keys, never commit it)
set -eu
cd "$(dirname "$0")"
: "${ANDROID_JAR:?set ANDROID_JAR to an android.jar of API 31 or newer}"
RES_JAR=${RES_JAR:-$ANDROID_JAR}
KEY_DIR=${KEY_DIR:-keys}

rm -rf build
mkdir -p build/gen build/classes dist "$KEY_DIR"

aapt package -f -m -J build/gen -M AndroidManifest.xml -S res -I "$RES_JAR"
javac --release 8 -Xlint:-options -cp "$ANDROID_JAR" -d build/classes src/app/yearleft/*.java build/gen/app/yearleft/R.java
if command -v d8 >/dev/null; then
    d8 --release --min-api 31 --lib "$ANDROID_JAR" --output build $(find build/classes -name '*.class')
else
    dalvik-exchange --dex --min-sdk-version=26 --output=build/classes.dex build/classes
fi
aapt package -f -M AndroidManifest.xml -S res -I "$RES_JAR" -F build/unsigned.apk
(cd build && aapt add unsigned.apk classes.dex >/dev/null)
zipalign -f 4 build/unsigned.apk build/aligned.apk

# Keep the same key: Android only updates an app signed with the key it was installed with.
if [ ! -f "$KEY_DIR/key.pk8" ]; then
    openssl req -x509 -newkey rsa:2048 -nodes -days 10000 -subj "/CN=Year Left" \
        -keyout "$KEY_DIR/key.pem" -out "$KEY_DIR/cert.pem" 2>/dev/null
    openssl pkcs8 -topk8 -nocrypt -in "$KEY_DIR/key.pem" -outform DER -out "$KEY_DIR/key.pk8"
    rm "$KEY_DIR/key.pem"
fi
apksigner sign --key "$KEY_DIR/key.pk8" --cert "$KEY_DIR/cert.pem" \
    --v2-signing-enabled true --v4-signing-enabled false --out dist/YearLeft.apk build/aligned.apk
apksigner verify dist/YearLeft.apk
echo "Built dist/YearLeft.apk"
