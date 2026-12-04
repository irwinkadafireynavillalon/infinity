#!/usr/bin/env bash
# -------------------------------------------------------------------
# security_functions.sh – 14 utilidades de seguridad y arquitectura para
# el proyecto KDF‑STUDIO MASTER SUITE.
# -------------------------------------------------------------------

# 1️⃣ lock_directory <dir>
#    Aplica permisos restrictivos (700) al directorio especificado.
lock_directory() {
    local dir="$1"
    if [[ -z "$dir" ]]; then
        echo "Uso: lock_directory <directorio>"
        return 1
    fi
    chmod 700 "$dir" && echo "[+] $dir ahora tiene permiso 700 (solo propietario)"
}

# 2️⃣ unlock_directory <dir>
#    Restaura permisos más laxos (755) al directorio.
unlock_directory() {
    local dir="$1"
    if [[ -z "$dir" ]]; then
        echo "Uso: unlock_directory <directorio>"
        return 1
    fi
    chmod 755 "$dir" && echo "[+] $dir ahora tiene permiso 755 (acceso público lectura/ejecución)"
}

# 3️⃣ check_port <puerto>
#    Verifica si un puerto está escuchando (TCP) usando ss.
check_port() {
    local port="$1"
    if [[ -z "$port" ]]; then
        echo "Uso: check_port <puerto>"
        return 1
    fi
    if ss -ltn | awk '{print $4}' | grep -E "[:.]$port$" >/dev/null; then
        echo "[✓] Puerto $port está LISTENING"
    else
        echo "[✗] Puerto $port NO está escuchando"
    fi
}

# 4️⃣ list_open_ports()
#    Lista todos los puertos TCP escuchando.
list_open_ports() {
    echo "Puertos TCP escuchando:"; ss -ltn | awk 'NR>1 {print $4}'
}

# 5️⃣ verify_dns <dominio>
#    Resuelve un dominio y muestra la IP obtenida.
verify_dns() {
    local domain="$1"
    if [[ -z "$domain" ]]; then
        echo "Uso: verify_dns <dominio>"
        return 1
    fi
    dig +short "$domain" || echo "[!] falló la resolución con dig"
}

# 6️⃣ test_dns_resolver()
#    Muestra los servidores DNS configurados en /etc/resolv.conf.
test_dns_resolver() {
    echo "Servidores DNS en /etc/resolv.conf:"; grep '^nameserver' /etc/resolv.conf || echo "[!] sin servers configurados"
}

# 7️⃣ get_firewall_rules()
#    Obtiene reglas de iptables (si ufw está instalado, muestra su estado).
get_firewall_rules() {
    if command -v ufw >/dev/null 2>&1; then
        echo "Estado de UFW:"; ufw status verbose
    else
        echo "Reglas iptables actuales:"; sudo iptables -L -n -v
    fi
}

# 8️⃣ check_privacy_rules()
#    Verifica que puertos críticos (8888, 4250) no estén expuestos públicamente.
check_privacy_rules() {
    local critical=(8888 4250)
    for p in "${critical[@]}"; do
        echo -n "Comprobando puerto $p … "
        # Ver si está LISTENING y si está aceptando desde cualquier IP (0.0.0.0)
        if ss -ltn "state listening" | awk '{print $4}' | grep -E "0.0.0.0:$p" >/dev/null; then
            echo "[✗] EXPUESTO a internet"
        else
            echo "[✓] NO expuesto públicamente"
        fi
    done
}

# 9️⃣ allow_port <puerto>
#    Añade regla firewall para permitir el puerto (TCP) desde cualquier origen.
allow_port() {
    local port="$1"
    if [[ -z "$port" ]]; then echo "Uso: allow_port <puerto>"; return 1; fi
    if command -v ufw >/dev/null 2>&1; then
        sudo ufw allow "$port/tcp" && echo "[+] UFW: puerto $port permitido"
    else
        sudo iptables -I INPUT -p tcp --dport "$port" -j ACCEPT && echo "[+] iptables: puerto $port permitido"
    fi
}

# 🔟 deny_port <puerto>
#    Bloquea puerto (TCP) en firewall.
deny_port() {
    local port="$1"
    if [[ -z "$port" ]]; then echo "Uso: deny_port <puerto>"; return 1; fi
    if command -v ufw >/dev/null 2>&1; then
        sudo ufw deny "$port/tcp" && echo "[+] UFW: puerto $port bloqueado"
    else
        sudo iptables -I INPUT -p tcp --dport "$port" -j DROP && echo "[+] iptables: puerto $port bloqueado"
    fi
}

# 1️⃣1️⃣ show_architecture()
#    Muestra arquitectura del CPU y tipo de sistema.
show_architecture() {
    echo "Arquitectura CPU: $(uname -m)"
    echo "Sistema operativo: $(uname -s) $(uname -r)"
}

# 1️⃣2️⃣ show_os_info()
#    Detalles del SO (versión, distribución).
show_os_info() {
    if [[ -f /etc/os-release ]]; then
        cat /etc/os-release
    else
        echo "[!] No se encontró /etc/os-release"
    fi
}

# 1️⃣3️⃣ reload_security()
#    Recarga firewall (ufw reload) o iptables (no necesario).
reload_security() {
    if command -v ufw >/dev/null 2>&1; then
        sudo ufw reload && echo "[+] UFW recargado"
    else
        echo "[!] No se usa UFW, iptables se aplica al instante"
    fi
}

# 1️⃣4️⃣ help_security()
#    Muestra resumen de todas las funciones del script.
help_security() {
    cat <<'EOF'
Funciones de security_functions.sh (14)
  lock_directory <dir>        – Aplica permisos 700 (solo propietario).
  unlock_directory <dir>      – Restaura permisos 755.
  check_port <puerto>         – Verifica si el puerto está LISTENING.
  list_open_ports             – Lista todos los puertos TCP escuchando.
  verify_dns <dominio>        – Resuelve dominio con dig.
  test_dns_resolver           – Muestra servidores DNS configurados.
  get_firewall_rules          – Muestra reglas de ufw o iptables.
  check_privacy_rules         – Asegura que puertos 8888 y 4250 no estén expuestos.
  allow_port <puerto>         – Abre puerto en firewall.
  deny_port <puerto>          – Cierra puerto en firewall.
  show_architecture           – CPU y tipo de kernel.
  show_os_info                – Información de la distribución.
  reload_security             – Recarga reglas firewall.
  help_security               – Este mensaje de ayuda.
EOF
}

# End of security_functions.sh
