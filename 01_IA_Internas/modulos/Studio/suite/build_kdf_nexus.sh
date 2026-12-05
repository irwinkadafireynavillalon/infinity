#!/usr/bin/env bash
# ============================================================
# BUILD KDF NEXUS APK — Script de compilación completo
# ============================================================
set -Eeuo pipefail

BUILD=/data/data/com.termux/files/home/KDF-LX-AO/01_IA_Internas/KDF_AI_Studio_Suite/kdf_nexus
ANDROID_JAR=/data/data/com.termux/files/usr/share/java/android.jar
FRAMEWORK_RES=/system/framework/framework-res.apk
KEYSTORE=/data/data/com.termux/files/home/KDF-LX-AO/01_IA_Internas/KDF_AI_Studio_Suite/kdf_nexus.keystore
OUTPUT_APK=/data/data/com.termux/files/home/KDF-LX-AO/02_Aplicaciones_APK/KDF-Nexus.apk
TERMUX_LIBS=/data/data/com.termux/files/usr/share/java

cd "$BUILD"

echo ""
echo "╔══════════════════════════════════════════════╗"
echo "║  ⚡ BUILD KDF NEXUS APK — Iniciando...       ║"
echo "╚══════════════════════════════════════════════╝"
echo ""

# 1. Compilar recursos
echo "[1/6] Compilando recursos XML con aapt2..."
mkdir -p build
aapt2 compile --dir res -o build/resources.zip

# 2. Link APK
echo "[2/6] Vinculando APK con aapt2 link..."
aapt2 link -I "$FRAMEWORK_RES" \
    --manifest AndroidManifest.xml \
    --java src \
    -o build/app.apk.unaligned \
    build/resources.zip \
    --auto-add-overlay

# 3. Compilar Java
echo "[3/6] Compilando Java con javac..."
mkdir -p build/obj
find src -name "*.java" > build/sources.txt
# Buscar notificationcompat
COMPAT_JAR=""
for candidate in \
    "$TERMUX_LIBS/androidx.core_core.jar" \
    "$TERMUX_LIBS/support-v4.jar" \
    "$TERMUX_LIBS/android-support-v4.jar"; do
    if [ -f "$candidate" ]; then COMPAT_JAR="$candidate"; break; fi
done

if [ -n "$COMPAT_JAR" ]; then
    CP="$ANDROID_JAR:$COMPAT_JAR"
else
    CP="$ANDROID_JAR"
fi

javac --release 8 -d build/obj \
    -cp "$CP" \
    @build/sources.txt 2>&1 || {
    echo "Reintentando sin androidx..."
    # Remover imports de androidx y usar solo framework
    sed -i 's/import androidx.core.app.ActivityCompat;//g' src/com/kdf/nexus/MainActivity.java
    sed -i 's/import androidx.core.app.NotificationCompat;//g' src/com/kdf/nexus/MainActivity.java
    sed -i 's/NotificationCompat.Builder/android.app.Notification.Builder/g' src/com/kdf/nexus/MainActivity.java
    sed -i 's/NotificationCompat.BigTextStyle/android.app.Notification.BigTextStyle/g' src/com/kdf/nexus/MainActivity.java
    javac --release 8 -d build/obj \
        -cp "$ANDROID_JAR" \
        @build/sources.txt
}

# 4. Generar DEX
echo "[4/6] Generando bytecode Dalvik (classes.dex)..."
dx --dex --output=build/classes.dex build/obj

# 5. Agregar DEX al APK
echo "[5/6] Empaquetando DEX..."
cd build
zip -u app.apk.unaligned classes.dex
cd ..

# 6. Zipalign y firma v1 + v2 + v3
echo "[6/6] Zipalign y firma criptográfica dual (v1 JAR + v2/v3 APK Scheme)..."
zipalign -f -p 4 build/app.apk.unaligned build/app.apk.aligned

apksigner sign \
    --ks "$KEYSTORE" \
    --ks-key-alias kdf_nexus \
    --ks-pass pass:kdfnexus2026 \
    --key-pass pass:kdfnexus2026 \
    --out "$OUTPUT_APK" \
    build/app.apk.aligned

# Copias adicionales: destinos locales obligatorios y USB solo si está montado.
mkdir -p "$HOME/builds_ai_studio" "$HOME/.kdf-studio/vault/kdf_immortal_vault"
cp -f "$OUTPUT_APK" "$HOME/builds_ai_studio/KDF-Nexus.apk"
cp -f "$OUTPUT_APK" "$HOME/.kdf-studio/vault/kdf_immortal_vault/KDF-Nexus.apk"
if [ -d "$HOME/usb_módem" ]; then
    cp -f "$OUTPUT_APK" "$HOME/usb_módem/KDF-Nexus.apk"
else
    echo "AVISO: no hay destino USB montado en $HOME/usb_módem; se omitió esa copia."
fi

echo ""
echo "╔══════════════════════════════════════════════╗"
echo "║  ✅ KDF-Nexus.apk COMPILADA CON ÉXITO!       ║"
echo "╚══════════════════════════════════════════════╝"
ls -lh "$OUTPUT_APK"
echo ""
echo "Instala en tu Moto G24 abriendo:"
echo "  /data/data/com.termux/files/home/KDF-LX-AO/02_Aplicaciones_APK/KDF-Nexus.apk"
