#!/bin/bash
# Build the signed APK:  ./build.sh <keystore> <out.apk>
# Needs: apt-get install aapt apksigner zipalign libandroid-23-java dalvik-exchange + a JDK
set -euo pipefail
KEY=$(realpath -m "$1"); OUT=$(realpath -m "$2"); cd "$(dirname "$0")"
JAR=${ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-23/android.jar}
B=$(mktemp -d); trap 'rm -rf "$B"' EXIT
mkdir "$B/classes" "$B/assets"; cp ../index.html "$B/assets/"
javac -nowarn -source 8 -target 8 -bootclasspath "$JAR" -d "$B/classes" $(find java -name '*.java')
dalvik-exchange --dex --min-sdk-version=24 --output="$B/classes.dex" "$B/classes"
aapt package -f -M AndroidManifest.xml -S res -A "$B/assets" -I "$JAR" -F "$B/raw.apk"
(cd "$B" && aapt add raw.apk classes.dex >/dev/null)
zipalign -f 4 "$B/raw.apk" "$B/aligned.apk"
# the keystore file itself is the secret; the password is only what keytool insists on
[ -f "$KEY" ] || keytool -genkeypair -keystore "$KEY" -storetype PKCS12 -storepass numbertoss -alias app \
  -keyalg RSA -keysize 2048 -validity 20000 -dname "CN=Number Toss"
apksigner sign --ks "$KEY" --ks-pass pass:numbertoss --ks-key-alias app --out "$OUT" "$B/aligned.apk"
rm -f "$OUT.idsig"; apksigner verify --verbose "$OUT" | head -5
