#!/data/data/com.termux/files/usr/bin/bash
# Script de compilación nativa en Termux con AAPT2, javac (Java 8), d8/dx y apksigner
set -e

APP_NAME="KDFNexus"
PKG_PATH="com/kdf/nexus"
ANDROID_JAR="${ANDROID_HOME:-$PREFIX/share/android-sdk}/platforms/android-34/android.jar"

mkdir -p build/gen build/obj build/apk

echo "[1/5] Compilando recursos XML con AAPT2..."
aapt2 compile --dir res -o build/resources.zip
aapt2 link -o build/apk/unsigned.apk \
  -I "$ANDROID_JAR" \
  --manifest AndroidManifest.xml \
  --java build/gen \
  --auto-add-overlay \
  build/resources.zip

echo "[2/5] Compilando código Java 8 con javac..."
javac -source 1.8 -target 1.8 -bootclasspath "$ANDROID_JAR" \
  -classpath "$ANDROID_JAR" \
  -d build/obj \
  build/gen/$PKG_PATH/R.java \
  src/$PKG_PATH/MainActivity.java

echo "[3/5] Convirtiendo bytecode a DEX (d8 / dx)..."
if command -v d8 >/dev/null 2>&1; then
  d8 --lib "$ANDROID_JAR" --output build/apk/ build/obj/$PKG_PATH/*.class
else
  dx --dex --output=build/apk/classes.dex build/obj
fi

echo "[4/5] Empaquetando classes.dex dentro del APK..."
cd build/apk
zip -uj unsigned.apk classes.dex
cd ../..

echo "[5/5] Alineando y firmando APK..."
zipalign -f 4 build/apk/unsigned.apk build/apk/${APP_NAME}-aligned.apk
apksigner sign --ks ~/.android/debug.keystore --ks-pass pass:android \
  --out ${APP_NAME}.apk build/apk/${APP_NAME}-aligned.apk

echo "✅ APK generado exitosamente: ${APP_NAME}.apk"
