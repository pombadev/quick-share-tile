#!/bin/bash
# Ubuntu: apt install aapt apksigner zipalign dalvik-exchange libandroid-23-java default-jdk
set -e
cd "$(dirname "$0")"
JAR=$(ls /usr/lib/android-sdk/platforms/android-23/android.jar /usr/share/java/com.android.android-23*.jar 2>/dev/null | head -1)
rm -rf out; mkdir -p out/gen out/stubs out/classes
aapt package -f -m -J out/gen -M app/AndroidManifest.xml -S app/res -I "$JAR" -0 arsc -F out/raw.apk
javac -nowarn --release 8 -cp "$JAR" -d out/stubs $(find stubs -name '*.java')
javac -nowarn --release 8 -cp "out/stubs:$JAR" -d out/classes $(find app/src out/gen -name '*.java')
$(command -v dalvik-exchange || command -v dx) --dex --min-sdk-version=24 --output=out/classes.dex out/classes
(cd out && aapt add raw.apk classes.dex)
zipalign -f -p 4 out/raw.apk out/aligned.apk
[ -f key.jks ] || keytool -genkeypair -keystore key.jks -storepass quickshare -keypass quickshare -alias k -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Quick Share Tile"
apksigner sign --ks key.jks --ks-pass pass:quickshare --out QuickShareTile.apk out/aligned.apk
