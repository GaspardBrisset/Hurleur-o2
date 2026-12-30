#!/bin/bash
# Compile l'APK (Ubuntu : aapt apksigner zipalign dalvik-exchange libandroid-23-java + JDK)
set -e; cd "$(dirname "$0")"
J=/usr/lib/android-sdk/platforms/android-23/android.jar
rm -rf build; mkdir -p build/gen build/cls build/t
javac -d build/t src/fr/gaspard/hurleur/Rules.java test/RulesTest.java
TZ=Europe/Paris java -cp build/t fr.gaspard.hurleur.RulesTest
aapt package -f -m -J build/gen -M AndroidManifest.xml -S res -I $J -F build/a.apk
javac -nowarn -source 8 -target 8 -bootclasspath $J -d build/cls $(find src build/gen -name '*.java')
dalvik-exchange --dex --min-sdk-version=24 --output=build/classes.dex build/cls
(cd build && aapt add a.apk classes.dex)
zipalign -f -p 4 build/a.apk build/b.apk
[ -f cle.pass ] || head -c 18 /dev/urandom | base64 | tr -d '\n' > cle.pass   # première compilation : nouvelle clé
[ -f cle.jks ] || keytool -genkeypair -keystore cle.jks -storepass:file cle.pass -keypass:file cle.pass -alias h -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Hurleur"
apksigner sign --ks cle.jks --ks-pass file:cle.pass --out Hurleur.apk build/b.apk
