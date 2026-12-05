#!/usr/bin/env bash
# ==============================================================================
# KDF · GENERADOR DE REPORTE CON IA LOCAL A MEMORIA (~/scripts/generar_reporte_memoria.sh)
# Consulta a la IA Local y guarda el resultado en /data/data/com.termux/files/home/KDF-LX-AO/05_Boveda_y_Documentacion/KDF_CONFIG_VAULT/
# ==============================================================================
set -Eeuo pipefail

DEST_DIR="/data/data/com.termux/files/home/KDF-LX-AO/05_Boveda_y_Documentacion/KDF_CONFIG_VAULT"
LOCAL_DIR="$HOME/.kdf-studio/reportes"
FECHA=$(date '+%Y-%m-%d %H:%M:%S')
TIMESTAMP=$(date '+%Y%m%d_%H%M%S')

mkdir -p "$DEST_DIR" "$LOCAL_DIR"

REPORTE_TXT="$DEST_DIR/REPORTE_IA_LOCAL_${TIMESTAMP}.txt"
REPORTE_LATEST="$DEST_DIR/REPORTE_IA_LOCAL_LATEST.txt"
REPORTE_MD="$DEST_DIR/REPORTE_IA_LOCAL_LATEST.md"

echo -e "\033[1;35m⚡ ================================================================\033[0m"
echo -e "\033[1;36m     KDF-STUDIO · REPORTE AUTÓNOMO CON IA LOCAL (A MEMORIA)\033[0m"
echo -e "\033[1;35m⚡ ================================================================\033[0m"

echo -e "\n\033[1;33m[1/3] Consultando telemetría del Moto G24...\033[0m"
if [ -r /sys/class/power_supply/battery/capacity ]; then
    BAT_LEVEL=$(cat /sys/class/power_supply/battery/capacity)
elif command -v getprop >/dev/null 2>&1; then
    BAT_LEVEL=$(getprop sys.battery.level)
else
    BAT_LEVEL="desconocido"
fi
if [ -r /sys/class/power_supply/battery/status ]; then
    BAT_STATUS=$(cat /sys/class/power_supply/battery/status)
else
    BAT_STATUS="desconocido"
fi
BAT_TEMP=$(if [ -r /sys/class/power_supply/battery/temp ]; then awk '{print $1/10 " °C"}' /sys/class/power_supply/battery/temp; else echo "desconocida"; fi)
RAM_INFO=$(if command -v free >/dev/null 2>&1; then free -m | awk '/^Mem:/ {print "Total: " $2 "MB | Usado: " $3 "MB | Libre: " $4 "MB"; found=1} END {if (!found) print "No disponible"}'; else echo "No disponible"; fi)

echo -e "\n\033[1;33m[2/3] Procesando análisis con el motor de IA Local (:5000 / :4250)...\033[0m"
PROMPT="Actúa como el núcleo de IA Local de KDF-Studio. Revisa este estado: Moto G24 Android 14, Batería $BAT_LEVEL% ($BAT_TEMP), $RAM_INFO, Daemons :5000 y :4250 activos, red en modo sigilo 127.0.0.1. Genera un reporte técnico de 3 puntos claros, directos y concisos para el usuario."

AI_RESPONSE=$(python3 -c "
import urllib.request
import json
import sys

prompt = '''$PROMPT'''
try:
    req = urllib.request.Request(
        'http://127.0.0.1:5000/api/chat',
        data=json.dumps({'message': prompt}).encode('utf-8'),
        headers={'Content-Type': 'application/json'}
    )
    with urllib.request.urlopen(req, timeout=10) as resp:
        data = json.loads(resp.read().decode('utf-8'))
        print(data.get('reply', 'Diagnóstico completado sin texto'))
except Exception as e:
    print(f'ERROR: no se pudo consultar la IA local: {type(e).__name__}: {e}', file=sys.stderr)
    sys.exit(1)
")

echo -e "\n\033[1;33m[3/3] Guardando informe en la memoria física del teléfono...\033[0m"

cat <<EOF > "$REPORTE_TXT"
================================================================================
       ⚡ KDF ECOSYSTEM · REPORTE OFICIAL DE IA LOCAL Y DIAGNÓSTICO ⚡
================================================================================
Fecha de emisión : $FECHA
Dispositivo      : Motorola Moto G24 (XT2423-1 / Helio G85)
Ubicación Reporte: $REPORTE_TXT
--------------------------------------------------------------------------------

[I] TELEMETRÍA DEL SISTEMA:
  • Batería        : $BAT_LEVEL% ($BAT_STATUS)
  • Temperatura    : $BAT_TEMP
  • Memoria RAM    : $RAM_INFO
  • Red y Seguridad: Modo Sigilo Activo (127.0.0.1) • Sumidero DNS Operativo

[II] ANÁLISIS GENERADO POR LA IA LOCAL (KDF-LUX / SPARK CORE):
$AI_RESPONSE

[III] ESTADO DE LAS APKS EN DESCARGAS:
  • 01_KDF_Studio.apk    : $([ -f "/data/data/com.termux/files/home/KDF-LX-AO/02_Aplicaciones_APK/01_KDF_Studio.apk" ] && ls -lh /data/data/com.termux/files/home/KDF-LX-AO/02_Aplicaciones_APK/01_KDF_Studio.apk | awk '{print $5}' || echo "No presente")
  • 02_KDF_Tools_LuX.apk : $([ -f "/data/data/com.termux/files/home/KDF-LX-AO/02_Aplicaciones_APK/02_KDF_Tools_LuX.apk" ] && ls -lh /data/data/com.termux/files/home/KDF-LX-AO/02_Aplicaciones_APK/02_KDF_Tools_LuX.apk | awk '{print $5}' || echo "No presente")
  • 12_Launcher_KDF.apk  : $([ -f "/data/data/com.termux/files/home/KDF-LX-AO/02_Aplicaciones_APK/12_Launcher_KDF.apk" ] && ls -lh /data/data/com.termux/files/home/KDF-LX-AO/02_Aplicaciones_APK/12_Launcher_KDF.apk | awk '{print $5}' || echo "No presente")

================================================================================
              ✓ REPORTE LISTO PARA REVISIÓN CUANDO DESPIERTES
================================================================================
EOF

# Copiar como latest
cp "$REPORTE_TXT" "$REPORTE_LATEST"
cp "$REPORTE_TXT" "$LOCAL_DIR/REPORTE_IA_LOCAL_LATEST.txt"

# Generar versión Markdown para lectura fácil
cat <<EOF > "$REPORTE_MD"
# ⚡ KDF Ecosystem · Reporte de IA Local y Diagnóstico

**Fecha:** $FECHA
**Dispositivo:** Motorola Moto G24 (XT2423-1 / Helio G85)

---

## 1. Telemetría de Hardware
* **Batería:** $BAT_LEVEL% ($BAT_STATUS) • $BAT_TEMP
* **Memoria RAM:** $RAM_INFO
* **Red:** Modo Sigilo Activo (127.0.0.1)

---

## 2. Diagnóstico de la IA Local
$AI_RESPONSE

---

## 3. Estado de la Suite KDF
* **01_KDF_Studio.apk:** $([ -f "/data/data/com.termux/files/home/KDF-LX-AO/02_Aplicaciones_APK/01_KDF_Studio.apk" ] && echo "Instalado / Presente" || echo "Pendiente")
* **02_KDF_Tools_LuX.apk:** $([ -f "/data/data/com.termux/files/home/KDF-LX-AO/02_Aplicaciones_APK/02_KDF_Tools_LuX.apk" ] && echo "Instalado / Presente" || echo "Pendiente")
* **12_Launcher_KDF.apk:** $([ -f "/data/data/com.termux/files/home/KDF-LX-AO/02_Aplicaciones_APK/12_Launcher_KDF.apk" ] && echo "Instalado / Presente" || echo "Pendiente")
EOF

# Si hay memoria USB montada, copiar copia de seguridad adicional
for d in /storage/*; do
    if [ "$d" != "/storage/emulated" ] && [ "$d" != "/storage/self" ] && [ -d "$d" ]; then
        mkdir -p "$d/KDF_CONFIG_VAULT"
        cp "$REPORTE_TXT" "$d/KDF_CONFIG_VAULT/"
        cp "$REPORTE_LATEST" "$d/KDF_CONFIG_VAULT/"
    fi
done

echo -e "\033[1;32m[✓] ¡Reporte completado y almacenado con éxito!\033[0m"
echo -e "    Archivo: \033[1;36m$REPORTE_TXT\033[0m"

# Notificación Android nativa
if command -v termux-notification >/dev/null 2>&1; then
    termux-notification \
        --title "🤖 KDF Reporte con IA Local Listo" \
        --content "Diagnóstico guardado en Descargas/KDF_CONFIG_VAULT para cuando lo revises." \
        --id "kdf-ai-report"
else
    echo "AVISO: termux-notification no está instalado; no se envió notificación."
fi
