#!/data/data/com.termux/files/usr/bin/bash

echo -e "\e[1;34m[+] Iniciando script de optimización para Termux...\e[0m"

# Verificar si hay conexión a internet antes de continuar
echo "[*] Comprobando conexión a internet..."
if ! ping -c 1 8.8.8.8 &> /dev/null; then
    echo -e "\e[1;31m[!] Error: No tienes conexión a internet. Conéctate a tu Wi-Fi Ultra de Megacable e intenta de nuevo.\e[0m"
    exit 1
fi

# Corregir y actualizar repositorios de Termux
echo "[*] Actualizando el gestor de paquetes (pkg)..."
termux-change-repo
pkg update -y && pkg upgrade -y

# Instalar herramientas esenciales de red y utilidades
echo "[*] Instalandor herramientas de diagnóstico de red..."
pkg install -y iproute2 dnsutils curl wget openssh

# Mostrar información básica de tu red local (IP y Puerta de enlace)
echo -e "\n\e[1;32m[✓] ¡Configuración completa con éxito!\e[0m"
echo -e "\e[1;36m=============================================\e[0m"
echo -e "\e[1;33mInformación de tu conexión actual:\e[0m"
echo -e "============================================="
ip route | grep default
echo -e "============================================="
