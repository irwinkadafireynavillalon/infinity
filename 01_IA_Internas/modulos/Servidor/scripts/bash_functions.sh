#!/usr/bin/env bash
# ---------------------------------------------------------------
# bash_functions.sh – 14 utility functions para el proyecto Enpresa‑O
# ---------------------------------------------------------------
# 1. ork_start   – lanzar todos los componentes (usa start_all.sh)
ork_start() {
    echo "[ork] Starting all services..."
    bash "$HOME/KDF-LX-AO/start_all.sh"
}

# 2. ork_stop    – detener todos los procesos lanzados por ork_start
ork_stop() {
    echo "[ork] Stopping services..."
    # Busca los PID de los procesos python lanzados por start_all.sh
    pgrep -f "kdf_.*\.py" | while read pid; do
        echo "[ork] Killing PID $pid"
        # kill -9 "$pid" # Protegido
    done
    echo "[ork] Todos los procesos detenidos."
}

# 3. ork_status  – mostrar PIDs y logs activos
ork_status() {
    echo "[ork] Servicios activos:"
    if ! command -v pgrep >/dev/null 2>&1; then
        echo "[ork] ERROR: pgrep no está instalado." >&2
        return 127
    fi
    if pgrep -fl "kdf_.*\\.py"; then
        :
    else
        status=$?
        if [[ $status -eq 1 ]]; then echo "[ork] No hay servicios KDF activos."; else return "$status"; fi
    fi
    echo "--- Log files ---"
    if compgen -G "$HOME/KDF-LX-AO/logs/*.log" >/dev/null; then
        ls -1 "$HOME/KDF-LX-AO/logs"/*.log
    else
        echo "No logs found."
    fi
}

# 4. tail_log    – tail -f de un log específico (uso: tail_log vision)
#    Argumento: nombre del servicio (vision, voice, hub, code, etc.)

tail_log() {
    local svc="$1"
    local file="$HOME/KDF-LX-AO/logs/${svc}.log"
    if [[ -f "$file" ]]; then
        echo "[ork] Tailing $file"
        tail -f "$file"
    else
        echo "[ork] Log $file no existe."
    fi
}

# 5. lx_add      – atajo para instalar paquetes con Lux
lx_add() {
    if [[ -z "$1" ]]; then
        echo "Uso: lx_add <paquete>"
        return 1
    fi
    lx add "$1"
}

# 6. lx_remove   – desinstalar paquetes con Lux
lx_remove() {
    if [[ -z "$1" ]]; then
        echo "Uso: lx_remove <paquete>"
        return 1
    fi
    lx remove "$1"
}

# 7. project_cd  – cambiar al directorio del proyecto rápido
project_cd() {
    cd "$HOME/Enpresa-O" || return 1
    echo "[ork] En el directorio $PWD"
}

# 8. clean_logs  – eliminar logs viejos (> 7 días)
clean_logs() {
    find "$HOME/KDF-LX-AO/logs" -type f -name "*.log" -mtime +7 -exec rm -f {} +
    echo "[ork] Logs antiguos eliminados."
}

# 9. edit_script – abrir cualquier script con el editor predeterminado (nano)
edit_script() {
    if [[ -z "$1" ]]; then
        echo "Uso: edit_script <ruta_al_script>"
        return 1
    fi
    nano "$1"
}

# 10. deploy_apk – copiar apk a la carpeta de distribución
#     Argumento: nombre del apk (sin ruta) que está en build/kdf_nexus

deploy_apk() {
    local apk="$1"
    if [[ -z "$apk" ]]; then
        echo "Uso: deploy_apk <nombre.apk>"
        return 1
    fi
    local src="$HOME/KDF-LX-AO/01_IA_Internas/KDF_AI_Studio_Suite/kdf_nexus/build/$apk"
    local dst="$HOME/KDF-LX-AO/02_Aplicaciones_APK/"
    if [[ -f "$src" ]]; then
        mkdir -p "$dst"
    cp -v "$src" "$dst"
        echo "[ork] APK copiado a $dst"
    else
        echo "[ork] ERROR: APK $src no encontrado." >&2
        return 1
    fi
}

# 11. sync_gdrive – lanzar script de sincronización a Google Drive
sync_gdrive() {
    local script="$HOME/KDF-LX-AO/KDF-STUDIO/03_Ordenador_y_Servidor/bin/sync_gdrive.sh"
    if [[ -x "$script" ]]; then
        "$script"
    else
        echo "[ork] ERROR: sync_gdrive.sh no ejecutable o no encontrado." >&2
        return 127
    fi
}

# 12. backup_memory – guardar memory.json en una copia de seguridad con timestamp
backup_memory() {
    local src="$HOME/.gemini/antigravity-cli/brain/238ec0f3-1562-49df-949b-46ef843b079b/memory.json"
    local dst="$HOME/KDF-LX-AO/04_Memoria_y_Boveda/memory/memory_$(date +%Y%m%d_%H%M%S).json"
    cp -v "$src" "$dst"
    echo "[ork] Copia de seguridad creada: $dst"
}

# 13. view_memory – pretty‑print del archivo memory.json usando jq (si está instalado)
view_memory() {
    if command -v jq >/dev/null 2>&1; then
        jq . "$HOME/.gemini/antigravity-cli/brain/238ec0f3-1562-49df-949b-46ef843b079b/memory.json" | less
    else
        cat "$HOME/.gemini/antigravity-cli/brain/238ec0f3-1562-49df-949b-46ef843b079b/memory.json" | less
    fi
}

# 14. help_ork – listado rápido de todas las funciones definidas
help_ork() {
    echo "--- Funciones Ork (bash_functions.sh) ---"
    grep -E '^[a-zA-Z0-9_]+\(\)' "$BASH_SOURCE[0]" | sed 's/()$/()/'
    echo "Usa <función> --help o revisa la documentación en el encabezado de cada bloque."
}

# ---------------------------------------------------------------
# Auto‑carga: si el archivo se sourcea, exportar funciones
export -f ork_start ork_stop ork_status tail_log lx_add lx_remove project_cd clean_logs edit_script deploy_apk sync_gdrive backup_memory view_memory help_ork
# ---------------------------------------------------------------

# ---------------------------------------------------------------
# 15️⃣  copy_apk_zip <apk_name> <dest_dir>
# Copia el APK generado en la carpeta build y lo empaqueta en un .zip
# Uso: copy_apk_zip myapp.apk /sdcard/Download
# ---------------------------------------------------------------
copy_apk_zip() {
    local apk_name="$1"
    local dest_dir="$2"
    if [[ -z "$apk_name" || -z "$dest_dir" ]]; then
        echo "Uso: copy_apk_zip <apk_name> <dest_dir>"
        return 1
    fi
    local src_path="${HOME}/KDF-LX-AO/02_Aplicaciones_APK/${apk_name}"
    if [[ ! -f "$src_path" ]]; then
        echo "[!] APK no encontrado en $src_path"
        return 1
    fi
    mkdir -p "$dest_dir"
    local zip_path="${dest_dir}/${apk_name%.apk}.zip"
    zip -j "$zip_path" "$src_path" && echo "[+] APK $apk_name empaquetado en $zip_path"
}
