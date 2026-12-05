#!/usr/bin/env bash
set -Eeuo pipefail

HOME_DIR="${HOME:-/data/data/com.termux/files/home}"
REPO_DIR="$HOME_DIR/Enpresa-O"
SUITE_DIR="$REPO_DIR/01_IA_Internas/KDF_AI_Studio_Suite"
ORCH_DIR="$REPO_DIR/orchestrator"
LOG_DIR="$HOME_DIR/logs"
mkdir -p "$LOG_DIR"

export PYTHONPATH="$REPO_DIR:${PYTHONPATH:-}"

mkdir -p "$REPO_DIR/Enpresa_O/orchestrator/tasks"
touch "$REPO_DIR/Enpresa_O/__init__.py" "$REPO_DIR/Enpresa_O/orchestrator/__init__.py" "$REPO_DIR/Enpresa_O/orchestrator/tasks/__init__.py"
[ -f "$REPO_DIR/Enpresa_O/orchestrator/tasks/example_task.py" ] || cat << 'PYEOF' > "$REPO_DIR/Enpresa_O/orchestrator/tasks/example_task.py"
def run():
    return {"status": "ok", "task": "Enpresa_O.orchestrator.tasks.example_task"}
PYEOF

start_service() {
    local name="$1"
    local script_path="$2"
    if [ ! -f "$script_path" ]; then echo "[lx] ERROR: missing service script: $script_path" >&2; return 1; fi
    if pgrep -f "$script_path" >/dev/null 2>&1; then
        echo "[lx] $name already running."
    else
        echo "[lx] Starting $name..."
        PYTHONPATH="$REPO_DIR:${PYTHONPATH:-}" nohup python3 "$script_path" > "$LOG_DIR/${name}.log" 2>&1 < /dev/null &
        sleep 1
        if pgrep -f "$script_path" >/dev/null 2>&1; then
            echo "[lx] $name started (pid $(pgrep -f "$script_path" | head -n1))."
        else
            echo "[lx] ERROR: failed to start $name. Check $LOG_DIR/${name}.log" >&2
            return 1
        fi
    fi
}

start_service "voice_assistant" "$SUITE_DIR/kdf_voice_assistant/main.py"
start_service "vision_studio" "$SUITE_DIR/kdf_vision_studio/main.py"
start_service "code_engine" "$SUITE_DIR/kdf_code_engine/main.py"
start_service "antigravity_hub" "$SUITE_DIR/kdf_antigravity_hub/main.py"

echo "[lx] Running orchestrator..."
cd "$REPO_DIR"
python3 "$ORCH_DIR/orchestrator.py"
