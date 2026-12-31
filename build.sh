#!/bin/bash
# Builds latch.apk. Needs: apt install aapt apksigner dalvik-exchange zipalign android-sdk-platform-23 default-jdk
# Sign with KEYSTORE=file.jks KEYSTORE_PASSWORD=... ./build.sh
set -euo pipefail
cd "$(dirname "$0")"
JAR=${ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-23/android.jar}
P=io/github/nemesis720/latch
rm -rf out latch.apk; mkdir -p out/gen out/cls out/test
javac -nowarn -d out/test src/$P/Gate.java src/$P/Pin.java test/GateTest.java
java -cp out/test io.github.nemesis720.latch.GateTest
mkdir -p out/watch
javac -nowarn -d out/watch $(find test/stubs -name '*.java') src/$P/{Gate,Pin,Store,WatchService}.java test/WatchTest.java
java -cp out/watch io.github.nemesis720.latch.WatchTest
aapt package -f -m -J out/gen -M AndroidManifest.xml -S res -I "$JAR" -0 arsc -F out/raw.apk
javac -nowarn -Xlint:-options -source 8 -target 8 -bootclasspath "$JAR" -d out/cls src/$P/*.java out/gen/$P/R.java
dalvik-exchange --dex --min-sdk-version=26 --output=out/classes.dex out/cls
(cd out && aapt add raw.apk classes.dex >/dev/null)
if aapt dump permissions out/raw.apk | grep -i uses-permission; then echo "STOP: a permission appeared"; exit 1; fi
if strings out/classes.dex | grep -E 'Ljava/net/|Landroid/webkit/|Ljavax/net/|Ljava/nio/channels/|LocalSocket|Landroid/system/|DexClassLoader|Ljava/lang/Runtime;|AccessibilityNodeInfo|getRootInActiveWindow|dispatchGesture'; then echo "STOP: network code appeared"; exit 1; fi
zipalign -f 4 out/raw.apk out/aligned.apk
: "${KEYSTORE:?set KEYSTORE and KEYSTORE_PASSWORD to sign}"
apksigner sign --ks "$KEYSTORE" --ks-pass env:KEYSTORE_PASSWORD --min-sdk-version 26 --out latch.apk out/aligned.apk
echo "latch.apk: no permissions, no network code, $(stat -c %s latch.apk) bytes"
