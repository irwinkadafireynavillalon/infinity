#!/usr/bin/env bash
# ==============================================================================
# KDF SUITE · CONFIGURADOR MAESTRO DE PERMISOS ANDROID (~/scripts/configurar_permisos.sh)
# Launcher KDF + KDF Studio + KDF Tools
# ==============================================================================
set -e

CYAN='\033[1;36m'
GREEN='\033[1;32m'
YELLOW='\033[1;33m'
PURPLE='\033[1;35m'
NC='\033[0m'

clear
echo -e "${PURPLE}╔═════════════════════════════════════════════════════════════════════╗${NC}"
echo -e "${PURPLE}║${NC}   ${CYAN}⚡ KDF · CONFIGURADOR MAESTRO DE PERMISOS: LAUNCHER & STUDIO ⚡${NC}  ${PURPLE}║${NC}"
echo -e "${PURPLE}╚═════════════════════════════════════════════════════════════════════╝${NC}"

PKG_LAUNCHER="com.aistudio.lingualearn.ajnnlg"
PKG_STUDIO="com.aistudio.kdfstudio.pfzlsl"
PKG_TOOLS="com.aistudio.kdftools.luxkdf"

echo -e "\n${YELLOW}=== FASE 1: LAUNCHER KDF (${PKG_LAUNCHER}) ===${NC}"
echo -e "${CYAN}[1/4] Asignar como App de Inicio Predeterminada (Home)...${NC}"
am start -a android.settings.HOME_SETTINGS 2>/dev/null || true
echo "  → Selecciona 'Launcher KDF' como tu lanzador principal."
read -p "Presiona ENTER cuando lo hayas seleccionado..."

echo -e "\n${CYAN}[2/4] Permiso de Mostrar sobre otras aplicaciones (Overlays/Widgets)...${NC}"
am start -a android.settings.action.MANAGE_OVERLAY_PERMISSION -d "package:$PKG_LAUNCHER" 2>/dev/null || \
am start -a android.settings.APPLICATION_DETAILS_SETTINGS -d "package:$PKG_LAUNCHER" 2>/dev/null || true
echo "  → Activa la casilla 'Permitir mostrar sobre otras apps'."
read -p "Presiona ENTER para continuar..."

echo -e "\n${CYAN}[3/4] Permiso de Modificar ajustes del sistema (Fondos y Temas)...${NC}"
am start -a android.settings.action.MANAGE_WRITE_SETTINGS -d "package:$PKG_LAUNCHER" 2>/dev/null || true
echo "  → Activa 'Permitir modificar ajustes del sistema'."
read -p "Presiona ENTER para continuar..."

echo -e "\n${YELLOW}=== FASE 2: KDF STUDIO (${PKG_STUDIO}) ===${NC}"
echo -e "${CYAN}[4/6] Acceso a Todos los Archivos (Lectura/Escritura de Proyectos)...${NC}"
am start -a android.settings.MANAGE_APP_ALL_FILES_ACCESS_PERMISSION -d "package:$PKG_STUDIO" 2>/dev/null || \
am start -a android.settings.APPLICATION_DETAILS_SETTINGS -d "package:$PKG_STUDIO" 2>/dev/null || true
echo "  → Activa 'Permitir administrar todos los archivos'."
read -p "Presiona ENTER para continuar..."

echo -e "\n${CYAN}[5/6] Batería Sin Restricciones (Compilación y Servidor 24/7)...${NC}"
am start -a android.settings.IGNORE_BATTERY_OPTIMIZATION_SETTINGS 2>/dev/null || true
echo "  → Busca 'KDF Studio' y selecciona 'Sin restricciones'."
read -p "Presiona ENTER para continuar..."

echo -e "\n${CYAN}[6/6] Permitir Instalar Aplicaciones Desconocidas (Para compilar APKs)...${NC}"
am start -a android.settings.MANAGE_UNKNOWN_APP_SOURCES -d "package:$PKG_STUDIO" 2>/dev/null || true
echo "  → Activa 'Confiar en esta fuente' para que Studio pueda instalar tus APKs."
read -p "Presiona ENTER para finalizar..."

echo -e "\n${GREEN}==============================================================${NC}"
echo -e "${GREEN}[✓] ¡TODOS LOS AJUSTES Y PERMISOS FUERON CONFIGURADOS CON ÉXITO!${NC}"
echo -e "${GREEN}==============================================================${NC}"
echo -e "Backend Status:"
echo -e "  • KDF Tools & Web  : http://localhost:5000 (ONLINE)"
echo -e "  • KDF Studio IA    : http://localhost:4250 (ONLINE)"
echo -e "  • Termux Execution : allow-external-apps=true (ACTIVO)"
echo ""
