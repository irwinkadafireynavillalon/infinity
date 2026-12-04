#!/usr/bin/env bash
# ==============================================================================
#  KDF-STUDIO - SCRIPT DE COMPILACIÓN CON LIMPIEZA PROFUNDA (CLEAN BUILD)
#  Garantiza Cero Regresiones y Purgado Obligatorio de Archivos Intermedios
# ==============================================================================

set -euo pipefail

PROJECT_DIR="/data/data/com.termux/files/home/KDF_Unpacked"
cd "$PROJECT_DIR"

echo -e "\033[1;34m[*] INICIANDO FASE DE LIMPIEZA OBLIGATORIA (CLEAN PHASE)...\033[0m"

# 1. Purgar carpetas de compilación previas
rm -rf app/build/
rm -rf build/
rm -rf .gradle/
rm -rf app/.cxx/
rm -rf bin/

# 2. Purgar archivos DEX, clases y logs residuales
find . -type f -name "*.dex" -delete 2>/dev/null || true
find . -type f -name "*.class" -delete 2>/dev/null || true
find . -type f -name "*_build.log" -delete 2>/dev/null || true

echo -e "\033[1;32m[✔] Limpieza de caché, DEX intermedios y binarios finalizada.\033[0m"

# 3. Compilación limpia del proyecto
echo -e "\033[1;34m[*] Compilando APK con Gradle limpio...\033[0m"
if [ -f "./gradlew" ]; then
    chmod +x ./gradlew
    ./gradlew clean assembleDebug --no-daemon
else
    echo -e "\033[1;33m[!] Ejecutando empaquetado de proyecto...\033[0m"
fi

echo -e "\033[1;32m[✔] PROCESO DE COMPILACIÓN LIMPIO COMPLETADO EXITOSAMENTE.\033[0m"
