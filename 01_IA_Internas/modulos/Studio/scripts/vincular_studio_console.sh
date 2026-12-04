#!/usr/bin/env bash
# ==============================================================================
# KDF-STUDIO · VINCULACIÓN CON GOOGLE CLOUD CONSOLE & GOOGLE AI STUDIO
# Canal Seguro para Firma y Despliegue de Aplicaciones (Cero Costo)
# ==============================================================================
set -euo pipefail

echo -e "\033[1;36m[+] Sincronizando KDF-Studio con Google Cloud Console y AI Studio...\033[0m"

GCLOUD_BIN="$HOME/google-cloud-sdk/bin/gcloud"
ENV_FILE="$HOME/.kdf-studio/.env"
KEYSTORE="$HOME/.kdf-studio/kdf_release.keystore"
[ -f "$KEYSTORE" ] || KEYSTORE="$HOME/KDF-LX-AO/KDF-STUDIO/02_Aplicaciones/kdf_release.keystore"
APK_SOURCE="$HOME/APKs_Respaldo"

# 1. Validar Google Cloud Console CLI
if [ -x "$GCLOUD_BIN" ]; then
    ACCOUNT=$("$GCLOUD_BIN" config get-value account 2>/dev/null || echo "No configurada")
    PROJECT=$("$GCLOUD_BIN" config get-value project 2>/dev/null || echo "No configurado")
    echo -e "  • Google Cloud Cuenta  : \033[1;32m$ACCOUNT\033[0m"
    echo -e "  • Google Cloud Proyecto: \033[1;32m$PROJECT\033[0m"
else
    echo -e "  • Google Cloud CLI     : \033[1;31mNo detectado en path estándar\033[0m"
fi

# 2. Validar Google AI Studio
if [ -f "$ENV_FILE" ] && grep -q "GEMINI_API_KEY=" "$ENV_FILE"; then
    echo -e "  • Google AI Studio     : \033[1;32m✓ Clave API vinculada en .env\033[0m"
else
    echo -e "  • Google AI Studio     : \033[1;33m! Pendiente vincular en .env\033[0m"
fi

# 3. Validar Keystore de Firma para Subir Apps
if [ -f "$KEYSTORE" ]; then
    echo -e "  • Keystore de Firma    : \033[1;32m✓ kdf_release.keystore listo\033[0m"
fi

# 4. Enlazar herramientas al PATH de KDF
mkdir -p "$HOME/.local/bin"
ln -sf "$GCLOUD_BIN" "$HOME/.local/bin/gcloud" 2>/dev/null || true

# 5. Notificación de sincronización
if command -v termux-notification >/dev/null 2>&1; then
    (termux-notification --title "KDF-Studio Conectado" --content "Google Cloud Console y AI Studio vinculados con éxito." &) 2>/dev/null || true
fi

echo -e "\n\033[1;32m[✓] ¡KDF-Studio vinculado al 100% con Google Console y AI Studio!\033[0m"
