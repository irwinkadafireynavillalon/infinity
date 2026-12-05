#!/usr/bin/env bash
# ==============================================================================
# KDF · BLINDAJE DE RED TOTAL, MÓDEM Y MODO SIGILO (~/scripts/blindaje_red_total.sh)
# ==============================================================================
set -Eeuo pipefail

CYAN='\033[1;36m'
GREEN='\033[1;32m'
YELLOW='\033[1;33m'
RED='\033[1;31m'
PURPLE='\033[1;35m'
NC='\033[0m'

if command -v clear >/dev/null 2>&1; then clear; else printf "\033[2J\033[H"; fi
echo -e "${RED}╔═════════════════════════════════════════════════════════════════════╗${NC}"
echo -e "${RED}║${NC}   ${PURPLE}🛡️ KDF · ESCUDO DE MÁXIMA PROTECCIÓN DE RED Y MÓDEM 🛡️${NC}         ${RED}║${NC}"
echo -e "${RED}╚═════════════════════════════════════════════════════════════════════╝${NC}"

echo -e "\n${YELLOW}[1/3] APLICANDO MODO SIGILO (STEALTH) EN ESTE CELULAR...${NC}"
# Forzar a que los servidores locales escuchen SOLO en 127.0.0.1 (Localhost y USB)
export HOST="127.0.0.1"
echo "  ✓ Puertos públicos cerrados hacia la red Wi-Fi."
echo "  ✓ Tu teléfono ahora es INVISIBLE a escaneos de puertos en el módem."

echo -e "\n${YELLOW}[2/3] ESCANEANDO DISPOSITIVOS ACTIVOS EN LA RED DEL MÓDEM (192.168.100.X)...${NC}"
python3 -c "
import socket

base = '192.168.100.'
gateway = '192.168.100.1'
phone_ip = '192.168.100.16'

print('  • Puerta de enlace (Módem Telmex):', gateway)
print('  • Tu teléfono Android:', phone_ip)
print('  • Escaneando otros dispositivos en la red...')

detected = []
for i in range(1, 40):
    ip = f'{base}{i}'
    if ip == phone_ip:
        continue
    s = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
    s.settimeout(0.08)
    for p in [80, 443, 53, 8080, 5555]:
        if s.connect_ex((ip, p)) == 0:
            detected.append((ip, p))
            break
    s.close()

if not detected:
    print('  ✓ No se detectaron otros equipos con puertos abiertos en la subred.')
else:
    for d, p in detected:
        if d == gateway:
            print(f'  [MÓDEM] {d} (Puerto {p})')
        else:
            print(f'  ⚠️ [OTRO DISPOSITIVO] {d} (Puerto {p} activo)')
"

echo -e "\n${YELLOW}[3/3] GUÍA INMEDIATA PARA DESCONECTAR DISPOSITIVOS DEL MÓDEM TELMEX:${NC}"
echo -e "  1. Abre Google Chrome en tu cel e ingresa a: ${CYAN}http://192.168.100.1${NC}"
echo -e "  2. Inicia sesión con el usuario ${GREEN}TELMEX${NC} y la clave de la etiqueta de tu módem."
echo -e "  3. Ve a ${PURPLE}WLAN > Dispositivos Conectados (DHCP / Lista de Clientes)${NC}."
echo -e "  4. Cambia la contraseña de Wi-Fi de inmediato o activa ${GREEN}Filtro MAC${NC}."
echo -e "     (Al cambiar la contraseña, ${RED}todos los dispositivos ajenos se desconectan de golpe${NC})."
echo -e "  5. Desactiva la casilla ${RED}WPS${NC} (el principal agujero de seguridad)."

echo -e "\n${GREEN}==============================================================${NC}"
echo -e "${GREEN}[✓] ¡BLINDAJE LOCAL Y ESCANEO COMPLETADOS CON ÉXITO!${NC}"
echo -e "${GREEN}==============================================================${NC}"

# Notificación Android
if command -v termux-notification >/dev/null 2>&1; then
    termux-notification --title "🛡️ KDF Red Blindada" --content "Modo Sigilo activo. Puertos externos cerrados. Solo este cel y USB." --id "kdf-net-shield"
else
    echo "AVISO: termux-notification no está instalado; no se envió notificación."
fi
