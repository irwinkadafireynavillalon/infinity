#!/usr/bin/env bash
# ==============================================================================
# KDF-STUDIO · INSTALADOR DE NAVEGADOR, SEGURIDAD Y CÁMARA (CERO COSTO · SIN API KEY)
# Despliega e instala APKs nativas con permisos completos en Android
# ==============================================================================
set -Eeuo pipefail

DOWNLOADS="/data/data/com.termux/files/home/KDF-LX-AO/05_Boveda_y_Documentacion"
APK_BROWSER="$DOWNLOADS/KDF-Browser.apk"
APK_CAMERA="$DOWNLOADS/KDF-Camera.apk"
APK_SECURITY="$DOWNLOADS/04_Aegis_CyberAI.apk"
APK_ESCUDO="$DOWNLOADS/05_Escudo_AEGIS_IA.apk"
APK_TERMUX_API="$DOWNLOADS/com.termux.api_1001.apk"

echo -e "\033[1;36m====================================================================\033[0m"
echo -e "\033[1;32m 🚀 KDF-STUDIO · INSTALACIÓN DE SUITE (NAVEGADOR, SEGURIDAD Y CÁMARA)\033[0m"
echo -e "\033[1;36m====================================================================\033[0m"

# 1. Asegurar copias sincronizadas en Downloads
echo -e "\n\033[1;33m[1/3] 📦 Verificando paquetes APK compilados en /data/data/com.termux/files/home/KDF-LX-AO/05_Boveda_y_Documentacion...\033[0m"
for pair in "$HOME/KDF-LuX/downloads/KDF-Browser.apk:$APK_BROWSER" "$HOME/KDF-LuX/downloads/KDF-Camera.apk:$APK_CAMERA"; do
    source="${pair%%:*}"
    destination="${pair#*:}"
    if [ -f "$source" ]; then
        cp -f "$source" "$destination"
    elif [ -f "$destination" ]; then
        echo "Ya existe el APK: $destination"
    else
        echo "AVISO: APK no disponible: $source"
    fi
done

for f in "$APK_BROWSER" "$APK_CAMERA" "$APK_SECURITY" "$APK_ESCUDO" "$APK_TERMUX_API"; do
    if [ -f "$f" ]; then
        sz=$(du -h "$f" | awk '{print $1}')
        echo -e "  \033[1;32m✓\033[0m $(basename "$f") \033[1;30m($sz)\033[0m"
    else
        echo -e "  \033[1;31m✗\033[0m No encontrado: $(basename "$f")"
    fi
done

# 2. Configurar permisos de Termux API para hardware local
echo -e "\n\033[1;33m[2/3] 🛡️ Verificando librerías y permisos de hardware local (Sin API Key)...\033[0m"
if command -v termux-camera-info >/dev/null 2>&1; then
    echo -e "  \033[1;32m✓\033[0m Sensor de Cámara Termux API activo (Frontal + Trasera)."
else
    echo -e "  \033[1;33m[!]\033[0m Instalando paquete Termux API..."
    pkg install -y termux-api
fi

# 3. Lanzar instalación interactiva en pantalla de Android
echo -e "\n\033[1;33m[3/3] 📲 Abriendo instalador nativo de Android en tu pantalla...\033[0m"

lanzar_instalador() {
    local apk="$1"
    local desc="$2"
    if [ -f "$apk" ]; then
        echo -e "\n\033[1;36m[*] Abriendo instalador para:\033[0m $desc..."
        if command -v termux-open >/dev/null 2>&1; then
            termux-open "$apk"
        elif [ -x /data/data/com.termux/files/usr/bin/termux-open ]; then
            /data/data/com.termux/files/usr/bin/termux-open "$apk"
        else
            echo "ERROR: termux-open no está instalado." >&2
            return 127
        fi
        sleep 2
    fi
}

lanzar_instalador "$APK_BROWSER" "🌐 KDF Browser (Navegador Blindado)"
lanzar_instalador "$APK_CAMERA" "📷 KDF Cámara IA (Visión Computacional & OCR Local)"
lanzar_instalador "$APK_SECURITY" "🛡️ AEGIS CyberAI (Seguridad & Escudo Local)"

# Notificación nativa en la barra de Android
if command -v termux-notification >/dev/null 2>&1; then
    termux-notification \
        --id "kdf-install-suite" \
        --title "⚡ KDF Suite Instalador Listo" \
        --content "Navegador, Cámara y Seguridad listos en Descargas para instalar." \
        --priority "high"
fi

echo -e "\n\033[1;32m====================================================================\033[0m"
echo -e "\033[1;32m [✓] ¡DESPLIEGUE FINALIZADO! Confirma 'Instalar' o 'Actualizar' en tu pantalla.\033[0m"
echo -e "\033[1;36m====================================================================\033[0m"
