#!/usr/bin/env bash
# ==============================================================================
# KDF · NEUTRALIZADOR Y SUMIDERO DE RASTREADORES (~/scripts/bloquear_rastreadores.sh)
# Bloqueo de dominios e IPs espía (Motorola, Lenovo, Google Analytics, Carrier)
# ==============================================================================
set -Eeuo pipefail

CYAN='\033[1;36m'
GREEN='\033[1;32m'
YELLOW='\033[1;33m'
RED='\033[1;31m'
PURPLE='\033[1;35m'
NC='\033[0m'

HOSTS_FILE="$PREFIX/etc/hosts"

echo -e "${RED}╔═════════════════════════════════════════════════════════════════════╗${NC}"
echo -e "${RED}║${NC}   ${PURPLE}🛑 KDF · BLOQUEADOR DE RASTREO Y TELEMETRÍA ANDROID / MOTO 🛑${NC}     ${RED}║${NC}"
echo -e "${RED}╚═════════════════════════════════════════════════════════════════════╝${NC}"

echo -e "\n${YELLOW}[1/3] APLICANDO SUMIDERO DNS (SINKHOLE) EN TERMUX ($HOSTS_FILE)...${NC}"

# Lista de dominios espía identificados en los binarios
DOMINIOS_ESPIA=(
    "mmactivation.appspot.com"
    "mmactivation-staging.appspot.com"
    "mot-ondevice-feedback.firebaseio.com"
    "moli.lenovo.com"
    "checkin.motorola.com"
    "telemetry.motorola.com"
    "cloud.motorola.com"
    "cota.motorola.com"
    "ssl.google-analytics.com"
    "www.google-analytics.com"
    "www.googletagmanager.com"
    "beacons.gvt2.com"
    "paris-75482.firebaseio.com"
)

# Respaldo de hosts original
cp "$HOSTS_FILE" "${HOSTS_FILE}.kdf.bak"

# Limpiar entradas previas de KDF Sinkhole si existen
sed -i '/# KDF_TRACKER_BLOCK_START/,/# KDF_TRACKER_BLOCK_END/d' "$HOSTS_FILE"

# Inyectar bloqueo apuntando a 0.0.0.0
echo "# KDF_TRACKER_BLOCK_START" >> "$HOSTS_FILE"
for dom in "${DOMINIOS_ESPIA[@]}"; do
    echo "0.0.0.0 $dom" >> "$HOSTS_FILE"
    echo -e "  ✓ Bloqueado localmente: ${RED}$dom${NC} -> 0.0.0.0"
done
echo "# KDF_TRACKER_BLOCK_END" >> "$HOSTS_FILE"

echo -e "\n${YELLOW}[2/3] BLINDAJE GLOBAL DE ANDROID (DNS PRIVADO)...${NC}"
echo -e "  Para que el bloqueo abarque ${GREEN}TODO EL CELULAR${NC} (no solo Termux):"
echo -e "  Se abrirá la pantalla de Redes e Internet de Android."
echo -e "  Toca en ${CYAN}'DNS Privado'${NC} y escribe:"
echo -e "  👉  ${GREEN}dns.adguard-dns.com${NC}  (o  ${GREEN}family.cloudflare-dns.com${NC})"

if ! am start -a android.settings.NETWORK_PROVIDER_SETTINGS; then
    echo "ERROR: Android no pudo abrir los ajustes de red/DNS." >&2
    exit 1
fi

echo -e "\n${YELLOW}[3/3] ACTUALIZANDO BÓVEDA DE RESPALDO KDF...${NC}"
BACKUP_SCRIPT="/data/data/com.termux/files/home/KDF-LX-AO/04_Ordenador_y_Sistema/scripts/respaldar_configuraciones.sh"
if [ ! -f "$BACKUP_SCRIPT" ]; then
    echo "ERROR: no existe el script de respaldo: $BACKUP_SCRIPT" >&2
    exit 1
fi
bash "$BACKUP_SCRIPT"

echo -e "\n${GREEN}==============================================================${NC}"
echo -e "${GREEN}[✓] ¡RASTREADORES NEUTRALIZADOS Y CONFIGURACIÓN RESPALDADA!${NC}"
echo -e "${GREEN}==============================================================${NC}"

# Notificación Android
if command -v termux-notification >/dev/null 2>&1; then
    termux-notification --title "🛑 KDF Rastreadores Neutralizados" --content "Dominios listados bloqueados a 0.0.0.0. Bóveda actualizada." --id "kdf-trackers-blocked"
else
    echo "AVISO: termux-notification no está instalado; no se envió notificación."
fi
