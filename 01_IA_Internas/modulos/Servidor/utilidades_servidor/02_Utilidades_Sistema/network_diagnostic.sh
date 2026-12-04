#!/usr/bin/env bash
# Diagnóstico de Red y Puertos para el Servidor Eterno

echo "=== DIAGNÓSTICO DE RED Y PUERTOS - SERVIDOR ETERNO ==="
echo "Fecha: $(date)"
echo ""

echo "[1] Puertos Activos en escucha (5000, 8000, 11434 u otros):"
if command -v ss &> /dev/null; then
    ss -tulpn | grep -E '5000|8000|11434|8080|5555' || echo "No se encontraron conexiones activas en puertos clave con ss."
elif command -v netstat &> /dev/null; then
    netstat -tuln | grep -E '5000|8000|11434|8080|5555' || echo "No se encontraron conexiones activas con netstat."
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
    ip addr show | grep -E 'inet |state UP'
else
    ifconfig 2>/dev/null || echo "ifconfig no disponible."
fi

echo ""
echo "=== FIN DEL DIAGNÓSTICO ==="
