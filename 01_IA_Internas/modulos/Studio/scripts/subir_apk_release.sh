#!/usr/bin/env bash
# ==============================================================================
# KDF-STUDIO · FIRMADOR Y SUBIDOR DE APLICACIONES (RELEASE PIPELINE)
# ==============================================================================
set -euo pipefail

APK_INPUT="${1:-}"
KEYSTORE="$HOME/.kdf-studio/kdf_release.keystore"
[ -f "$KEYSTORE" ] || KEYSTORE="$HOME/KDF-LX-AO/KDF-STUDIO/02_Aplicaciones/kdf_release.keystore"
GCLOUD="$HOME/google-cloud-sdk/bin/gcloud"

if [ -z "$APK_INPUT" ] || [ ! -f "$APK_INPUT" ]; then
    echo "Uso: $0 <ruta_al_archivo_apk>"
    exit 1
fi

echo -e "\033[1;36m[+] Preparando binario: $(basename "$APK_INPUT")...\033[0m"

# 1. Verificar apksigner o zipalign
if ! command -v apksigner >/dev/null 2>&1; then
    echo "ERROR: apksigner no está instalado; no se publicará un APK sin firma verificada." >&2
    exit 127
fi
if [ ! -f "$KEYSTORE" ]; then
    echo "ERROR: no existe el keystore de firma: $KEYSTORE" >&2
    exit 1
fi
echo "[*] Firmando APK con firma de producción de KDF Studio..."
apksigner sign --ks "$KEYSTORE" --ks-pass pass:android "$APK_INPUT"
apksigner verify "$APK_INPUT"
echo -e "\033[1;32m[✓] Firma APK verificada.\033[0m"

# 2. Despliegue en Google Cloud Storage / Console
BUCKET="gs://kdf-studio-releases"
echo "[*] Verificando canal de subida a Google Cloud Console..."
if "$GCLOUD" storage buckets describe "$BUCKET" >/dev/null 2>&1; then
    echo "[*] Subiendo a $BUCKET/..."
    "$GCLOUD" storage cp "$APK_INPUT" "$BUCKET/"
    echo -e "\033[1;32m[✓] ¡APK desplegada en Google Cloud Console!\033[0m"
else
    echo "[i] Bucket no configurado o offline. El APK firmado está listo para subir por la consola web o Play Console."
fi

if command -v termux-notification >/dev/null 2>&1; then
    termux-notification --title "APK Lista para Console" --content "$(basename "$APK_INPUT") lista para despliegue."
else
    echo "AVISO: termux-notification no está instalado; no se envió notificación."
fi
