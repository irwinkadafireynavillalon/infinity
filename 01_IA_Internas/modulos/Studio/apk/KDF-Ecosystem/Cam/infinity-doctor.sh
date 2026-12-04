#!/data/data/com.termux/files/usr/bin/bash
# infinity-doctor: diagnostica por qué Infinity "no detecta el llama". No cambia nada.
# Uso: bash infinity-doctor.sh  (pégame la salida completa)

echo "== Procesos llama =="
pgrep -fa "llama|gguf" || echo "(ninguno corriendo)"

echo; echo "== Puertos escuchando (4444 4445 4250 5000 8888 4446) =="
for p in 4444 4445 4250 5000 8888 4446; do
  if (exec 3<>/dev/tcp/127.0.0.1/$p) 2>/dev/null; then echo "$p: ABIERTO"; else echo "$p: cerrado"; fi
done

echo; echo "== Respuesta del llama =="
for p in 4444 4250; do
  for path in health v1/models; do
    code=$(curl -s -m 4 -o /dev/null -w "%{http_code}" "http://127.0.0.1:$p/$path" 2>/dev/null)
    echo "http://127.0.0.1:$p/$path -> ${code:-sin respuesta}"
  done
done
echo "(401/403 = el servidor vive pero pide API key; 000/sin respuesta = apagado)"

echo; echo "== Binario y modelos =="
command -v llama-server || echo "llama-server NO está en el PATH"
find "$HOME" -maxdepth 4 -name "*.gguf" -size +1M 2>/dev/null | head -5

echo; echo "== Scripts que mencionan puertos =="
grep -rIlE "4444|4250|llama-server" "$HOME" --include="*.sh" --include="*.py" --include=".bashrc" 2>/dev/null | head -15

echo; echo "== Últimas líneas de logs de llama =="
for f in "$HOME"/*llama*.log "$HOME"/.infinity/*.log "$HOME"/*.log; do
  [ -f "$f" ] && { echo "--- $f"; tail -n 8 "$f"; }
done 2>/dev/null | head -40

echo; echo "Lectura rápida:"
echo " - Si 4250 está abierto y 4444 cerrado: Infinity busca en 4444 pero el llama viejo sigue en 4250."
echo " - Si ambos cerrados: el llama no está encendido (falta el comando que lo arranca)."
echo " - Si 4444 abierto pero /health falla con 401: falta la API key en la configuración de Infinity."
