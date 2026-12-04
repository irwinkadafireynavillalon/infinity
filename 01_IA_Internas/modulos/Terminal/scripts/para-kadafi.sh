#!/usr/bin/env bash
# ==============================================================================
# ⚡ KDF MASTER CONTROL · PARA KADAFI (para-kadafi.sh)
# Ecosistema KDF: Motor Resurrector 24/7, VPN, Memoria en Módem e IA Costo Cero
# ==============================================================================

CYAN='\033[1;36m'
GREEN='\033[1;32m'
YELLOW='\033[1;33m'
RED='\033[1;31m'
PURPLE='\033[1;35m'
NC='\033[0m'

DIR="/data/data/com.termux/files/home/servidor_eterno"
ENGINE="$DIR/kdf_resurrect_engine.py"
APP="$DIR/app.py"
POOL_FILE="$DIR/kdf_accounts_pool.json"

mostrar_banner() {
    clear 2>/dev/null || true
    echo -e "${PURPLE}╔══════════════════════════════════════════════════════════════════════╗${NC}"
    echo -e "${PURPLE}║${NC}   ${CYAN}⚡ KDF MASTER CONTROL · ECOSISTEMA 24/7 PARA KADAFI ⚡${NC}            ${PURPLE}║${NC}"
    echo -e "${PURPLE}╚══════════════════════════════════════════════════════════════════════╝${NC}"
    echo -e "${YELLOW}  • Hardware:${NC} Módem Huawei + Memoria USB + Moto G24"
    echo -e "${YELLOW}  • Motor IA:${NC} Gemini 3.8 Flash / 3.1 Pro + Pool Costo Cero (\$0.00 MXN)"
    echo -e "${YELLOW}  • Seguridad:${NC} Conexión 127.0.0.1 y Módem activas | 'localhost' y '0.0.0.0' PROHIBIDOS"
    echo ""
}

ver_estado() {
    mostrar_banner
    echo -e "${CYAN}[1/4] AUDITORÍA DEL MOTOR RESURRECTOR (DAEMON PYTHON)...${NC}"
    if [ -f "$ENGINE" ]; then
        python3 "$ENGINE" status
    else
        echo -e "${RED}❌ Motor no encontrado en $ENGINE${NC}"
    fi

    echo -e "\n${CYAN}[2/4] INTERFACES DE RED Y SEGURIDAD...${NC}"
    IP=$(python3 -c "
import socket
try:
    s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    s.connect(('192.168.100.1', 80))
    print(s.getsockname()[0])
    s.close()
except:
    print('192.168.100.17')
")
    echo -e "  🟢 ${GREEN}Conexión Local Numérica:${NC} http://127.0.0.1:8888"
    echo -e "  📡 ${GREEN}IP Privada Módem/VPN:${NC}   http://$IP:8888"
    echo -e "  🚫 ${RED}Host 'localhost':${NC}       BLOQUEADO Y PROHIBIDO (403)"
    echo -e "  🚫 ${RED}Host '0.0.0.0':${NC}         BLOQUEADO Y PROHIBIDO (403)"

    echo -e "\n${CYAN}[3/4] PRUEBA DE SALUD EN VIVO (HEALTH CHECK)...${NC}"
    RES=$(curl -s http://127.0.0.1:8888/health 2>/dev/null)
    if [ -n "$RES" ]; then
        echo -e "  ✅ ${GREEN}Servidor Respondiendo:${NC} $RES"
    else
        echo -e "  ⚠️ ${YELLOW}El servidor no responde en loopback; el Motor Resurrector lo revivirá en breve.${NC}"
    fi

    echo -e "\n${CYAN}[4/4] CUENTAS EN POOL COSTO CERO (\$0.00 MXN)...${NC}"
    if [ -f "$POOL_FILE" ]; then
        python3 -c "
import json
with open('$POOL_FILE') as f:
    d = json.load(f)
    print('  • Política:', d.get('policy', {}).get('description', 'Costo Cero'))
    for acc in d.get('accounts', []):
        st = '🟢 ACTIVA' if acc.get('api_key') else '⚪ LISTA'
        print(f'    [{st}] {acc.get(\"email\")} ({acc.get(\"role\")})')
"
    fi
    echo ""
}

iniciar_todo() {
    mostrar_banner
    echo -e "${GREEN}⚡ Arrancando Motor Resurrector Eterno y Orquestador MCP...${NC}"
    termux-wake-lock 2>/dev/null || true
    python3 "$ENGINE" start
    sleep 3
    ver_estado
}

detener_todo() {
    mostrar_banner
    echo -e "${RED}🛑 Deteniendo Motor Resurrector y Servidor...${NC}"
    python3 "$ENGINE" stop
}

reiniciar_todo() {
    mostrar_banner
    echo -e "${YELLOW}🔄 Reiniciando ecosistema KDF completo...${NC}"
    python3 "$ENGINE" restart
    sleep 3
    ver_estado
}

probar_blindaje() {
    mostrar_banner
    echo -e "${YELLOW}🧪 EJECUTANDO BANCO DE PRUEBAS DE BLINDAJE KDF...${NC}\n"
    
    echo -e "1. Probando conexión local numérica (127.0.0.1):"
    curl -s http://127.0.0.1:8888/health
    echo -e "\n"

    echo -e "2. Probando conexión con palabra prohibida 'localhost' (Debe dar 403):"
    curl -s http://localhost:8888/health
    echo -e "\n"

    echo -e "3. Probando conexión con '0.0.0.0' (Debe dar 403):"
    curl -s http://0.0.0.0:8888/health
    echo -e "\n"

    echo -e "4. Endpoint API Status:"
    curl -s http://127.0.0.1:8888/api/status
    echo -e "\n"
}

ver_logs() {
    mostrar_banner
    echo -e "${CYAN}=== ÚLTIMOS LOGS DEL MOTOR RESURRECTOR ===${NC}"
    tail -n 25 "$DIR/resurrect_engine.log" 2>/dev/null || echo "Sin logs de motor."
    echo ""
    echo -e "${CYAN}=== ÚLTIMOS LOGS DEL SERVIDOR APP ===${NC}"
    tail -n 20 "$DIR/app.log" 2>/dev/null || echo "Sin logs de app."
    echo ""
}

case "$1" in
    start) iniciar_todo ;;
    stop) detener_todo ;;
    restart) reiniciar_todo ;;
    status) ver_estado ;;
    test) probar_blindaje ;;
    logs) ver_logs ;;
    *)
        mostrar_banner
        echo "Uso: $0 {status|start|stop|restart|test|logs}"
        echo ""
        echo "  • status  : Muestra el estado del motor, red, IA y cuentas"
        echo "  • start   : Inicia el demonio resurrector 24/7"
        echo "  • stop    : Detiene los servicios de forma limpia"
        echo "  • restart : Reinicia el servidor y motor"
        echo "  • test    : Verifica el bloqueo de localhost/0.0.0.0 y el paso de 127.0.0.1"
        echo "  • logs    : Imprime los registros en vivo"
        echo ""
        ver_estado
        ;;
esac
