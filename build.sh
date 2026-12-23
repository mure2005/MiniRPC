#!/bin/bash
set -e
J=/usr/lib/android-sdk/platforms/android-23/android.jar
rm -rf out && mkdir -p out/obj
javac -nowarn -source 8 -target 8 -bootclasspath $J -d out/obj src/mine/rpc/*.java
dalvik-exchange --dex --min-sdk-version=21 --output=out/classes.dex out/obj
aapt package -f -M AndroidManifest.xml -I $J -F out/u.apk
(cd out && zip -q u.apk classes.dex && zipalign -f 4 u.apk a.apk)
[ -f debug.jks ] || keytool -genkeypair -keystore debug.jks -storepass android -keypass android -alias a -keyalg RSA -keysize 2048 -validity 9999 -dname CN=MiniRPC
apksigner sign --ks debug.jks --ks-pass pass:android --out out/MiniRPC.apk out/a.apk
