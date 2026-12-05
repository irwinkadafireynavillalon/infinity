#!/usr/bin/env bash
set -Eeuo pipefail
# Diagnóstico de Red y Puertos para el Servidor Eterno

echo "=== DIAGNÓSTICO DE RED Y PUERTOS - SERVIDOR ETERNO ==="
echo "Fecha: $(date)"
echo ""

echo "[1] Puertos Activos en escucha (5000, 8000, 11434 u otros):"
if command -v ss &> /dev/null; then
    if ss -tulpn | grep -E '5000|8000|11434|8080|5555'; then
        :
    else
        status=$?
        if [ "$status" -eq 1 ]; then echo "No se encontraron conexiones activas en puertos clave con ss."; else echo "ERROR: ss/grep falló ($status)." >&2; exit "$status"; fi
    fi
elif command -v netstat &> /dev/null; then
    if netstat -tuln | grep -E '5000|8000|11434|8080|5555'; then
        :
    else
        status=$?
        if [ "$status" -eq 1 ]; then echo "No se encontraron conexiones activas con netstat."; else echo "ERROR: netstat/grep falló ($status)." >&2; exit "$status"; fi
    fi
else
    echo "Herramienta ss o netstat no disponible."
fi

echo ""
echo "[2] Conectividad de Red Externa:"
if ping -c 1 8.8.8.8 &> /dev/null; then
    echo "✓ Conectividad a Internet (Google DNS 8.8.8.8) OK"
else
    echo "✗ Sin conexión a Internet o ICMP bloqueado."
fi

echo ""
echo "[3] Estado de Interfaces de Red:"
if command -v ip &> /dev/null; then
    if ip addr show | grep -E 'inet |state UP'; then
        :
    else
        status=$?
        if [ "$status" -ne 1 ]; then echo "ERROR: ip/grep falló ($status)." >&2; exit "$status"; fi
        echo "No se encontraron interfaces IPv4/UP."
    fi
else
    if command -v ifconfig >/dev/null 2>&1; then
        ifconfig
    else
        echo "Herramienta ifconfig no disponible."
    fi
fi

echo ""
echo "=== FIN DEL DIAGNÓSTICO ==="
