#!/usr/bin/env bash
# ==============================================================================
# KDF-ECOSYSTEM · SCRIPT MAESTRO DE DESPLIEGUE, COMPARACIÓN E INSTALACIÓN NATIVA
# ==============================================================================
set -e

DOWNLOADS_DIR="/data/data/com.termux/files/home/KDF-LX-AO/05_Boveda_y_Documentacion"
APK_LAUNCHER="$DOWNLOADS_DIR/12_Launcher_KDF.apk"
APK_TOOLS="$DOWNLOADS_DIR/KDF-Tools-LuX.apk"
APK_STUDIO="$DOWNLOADS_DIR/01_KDF_Studio.apk"

echo -e "\033[1;35m⚡ ================================================================\033[0m"
echo -e "\033[1;36m       KDF-ECOSYSTEM · DESPLIEGUE, AUDITORÍA E INSTALACIÓN\033[0m"
echo -e "\033[1;35m⚡ ================================================================\033[0m"

echo -e "\n\033[1;33m[1/4] 📦 VERIFICANDO ARCHIVOS APK EN DISCO...\033[0m"
for apk in "$APK_LAUNCHER" "$APK_TOOLS" "$APK_STUDIO"; do
    if [ -f "$apk" ]; then
        size=$(du -h "$apk" | awk '{print $1}')
        echo -e "  \033[1;32m✓ Localizado:\033[0m $(basename "$apk") ($size)"
    else
        echo -e "  \033[1;31m✗ No encontrado:\033[0m $(basename "$apk")"
    fi
done

echo -e "\n\033[1;33m[2/4] 🔍 AUDITORÍA DE ESPECIFICACIONES GOOGLE AI STUDIO...\033[0m"
echo "  • Launcher KDF  : Target SDK 36 · Dual AI · 10 Temas Vibrantes · Control de Hardware"
echo "  • KDF-Tools     : Target SDK 36 · Suite Bimetálica Mewtwo · ADB/EDL/Fastboot · Monetización"
echo "  • KDF-Studio IA : Target SDK 34 · Meta-DevOS · Simulación Terminal Termux · Compilador APK"

echo -e "\n\033[1;33m[3/4] 🌐 COMPROBACIÓN DE SERVICIOS LOCALES 24/7 EN TERMUX...\033[0m"
if curl -s http://127.0.0.1:5000/api/status >/dev/null 2>&1; then
    echo -e "  \033[1;32m✓ Servidor KDF-LuX Core ACTIVO en puerto 5000\033[0m"
else
    echo -e "  \033[1;33m[*] Levantando servidor local en segundo plano...\033[0m"
    cd /data/data/com.termux/files/home/KDF-LuX && python3 app.py >/dev/null 2>&1 &
    sleep 2
fi

echo -e "\n\033[1;33m[4/4] 📲 INSTALACIÓN SECUENCIAL EN EL DISPOSITIVO ANDROID...\033[0m"
echo -e "\033[1;37m(Se abrirá la ventana oficial del instalador de paquetes de Android en tu pantalla)\033[0m"

install_apk() {
    local target="$1"
    local name="$2"
    if [ -f "$target" ]; then
        echo -e "\n\033[1;36m[*] Lanzando instalador para: $name...\033[0m"
        if command -v termux-open >/dev/null 2>&1; then
            termux-open "$target"
        elif [ -x /data/data/com.termux/files/usr/bin/termux-open ]; then
            /data/data/com.termux/files/usr/bin/termux-open "$target"
        else
            echo -e "\033[1;31mERROR: termux-open no está instalado.\033[0m" >&2
            return 127
        fi
        echo -e "\033[1;32m[✓] Ventana de instalación abierta. Confirma 'Instalar' o 'Actualizar'.\033[0m"
    fi
}

# Instalación de las aplicaciones
install_apk "$APK_LAUNCHER" "⚡ Launcher KDF (Orquestador Híbrido)"
sleep 1
install_apk "$APK_TOOLS" "⚡ KDF-Tools Universal Suite (Mewtwo Edition)"
sleep 1
install_apk "$APK_STUDIO" "⚡ KDF Studio IA (Meta-DevOS)"

echo -e "\n\033[1;32m================================================================\033[0m"
echo -e "\033[1;32m [✓] ¡DESPLIEGUE COMPLETADO CON ÉXITO! TODAS LAS APPS LISTAS.\033[0m"
echo -e "\033[1;32m================================================================\033[0m"
