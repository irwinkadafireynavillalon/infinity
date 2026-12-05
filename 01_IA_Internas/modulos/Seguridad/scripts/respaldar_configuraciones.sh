#!/usr/bin/env bash
# ==============================================================================
# KDF · BÓVEDA MAESTRA DE CONFIGURACIONES (~/scripts/respaldar_configuraciones.sh)
# Respaldar TODAS las configuraciones, reglas, scripts y perfiles creados
# ==============================================================================
set -Eeuo pipefail

CYAN='\033[1;36m'
GREEN='\033[1;32m'
YELLOW='\033[1;33m'
PURPLE='\033[1;35m'
NC='\033[0m'

FECHA=$(date +%Y%m%d_%H%M%S)
VAULT_DIR="/data/data/com.termux/files/home/KDF-LX-AO/05_Boveda_y_Documentacion/KDF_CONFIG_VAULT"
LOCAL_VAULT="$HOME/.kdf-studio/config_vault"
PAQUETE="KDF_CONFIGS_MASTER_${FECHA}.tar.gz"

mkdir -p "$VAULT_DIR" "$LOCAL_VAULT"

echo -e "${PURPLE}╔═════════════════════════════════════════════════════════════════════╗${NC}"
echo -e "${PURPLE}║${NC}   ${CYAN}⚡ KDF · GENERADOR DE BÓVEDA DE CONFIGURACIONES Y SEGURIDAD ⚡${NC}  ${PURPLE}║${NC}"
echo -e "${PURPLE}╚═════════════════════════════════════════════════════════════════════╝${NC}"

echo -e "\n${YELLOW}[*] Empaquetando configuraciones maestras...${NC}"

# Crear archivo temporal con la lista de configuraciones
TEMP_TAR="/tmp/$PAQUETE"
trap 'rm -f "$TEMP_TAR"' EXIT
tar -czf "$TEMP_TAR" \
    -C "$HOME" \
    AGENTS.md \
    GEMINI.md \
    scripts \
    .termux/termux.properties \
    .termux/boot \
    servidor_eterno/control.sh \
    KDF-LuX/config \
    KDF-LuX/.env

# Copiar a la bóveda local de Termux y a Descargas del teléfono
cp "$TEMP_TAR" "$LOCAL_VAULT/$PAQUETE"
cp "$TEMP_TAR" "$VAULT_DIR/$PAQUETE"
cp "$TEMP_TAR" "$VAULT_DIR/KDF_CONFIGS_LATEST.tar.gz"

echo -e "  ✓ Bóveda interna Termux: ${GREEN}$LOCAL_VAULT/$PAQUETE${NC}"
echo -e "  ✓ Memoria del teléfono  : ${GREEN}$VAULT_DIR/$PAQUETE${NC}"

# Buscar memoria USB OTG montada para copia automática
USB_DIR=""
for d in /storage/*; do
    if [ "$d" != "/storage/emulated" ] && [ "$d" != "/storage/self" ] && [ -d "$d" ]; then
        USB_DIR="$d"
        break
    fi
done

if [ -n "$USB_DIR" ]; then
    mkdir -p "$USB_DIR/KDF_CONFIG_VAULT"
    cp "$TEMP_TAR" "$USB_DIR/KDF_CONFIG_VAULT/"
    echo -e "  ✓ Memoria USB OTG      : ${GREEN}$USB_DIR/KDF_CONFIG_VAULT/$PAQUETE${NC}"
fi

echo -e "\n${GREEN}==============================================================${NC}"
echo -e "${GREEN}[✓] ¡TODAS TUS CONFIGURACIONES QUEDARON GUARDADAS Y BLINDADAS!${NC}"
echo -e "${GREEN}==============================================================${NC}"

# Notificación Android
if command -v termux-notification >/dev/null 2>&1; then
    termux-notification --title "🛡️ KDF Bóveda de Configs" --content "Respaldo de configuraciones guardado con éxito." --id "kdf-vault-backup"
else
    echo "AVISO: termux-notification no está instalado; no se envió notificación."
fi
