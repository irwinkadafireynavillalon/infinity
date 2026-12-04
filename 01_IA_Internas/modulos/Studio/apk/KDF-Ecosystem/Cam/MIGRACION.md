# Migración a Infinity (4444 / 4445)

Instrucciones para el agente que corre en Termux (Claude Code + termux-mcp). Datos base: `inventario.txt` del repo infinity-puente (regenerar con `inf-conexion`).

## Reglas del usuario (no negociables)
- 4444 = hub llama (API). 4445 = interfaz Infinity (NO cambiarle el diseño, solo conectar funciones). Fuera 5000, 8888, 4250, 4251.
- Solo llama + Python. Cero scripts que creen scripts, cero duplicados (se queda el nuevo), cero huérfanos.
- Al borrar un script con atajo, quitar también el atajo (.bashrc / kdf-banner).
- Respaldo = GitHub. No crear copias locales nuevas. Si hay duda de que algo esté en GitHub, preguntar antes de borrar.
- No tocar pool gratuito ni modelos locales sin preguntar. No imprimir claves.
- Máximo 2 intentos por problema; si falla, parar y reportar. Reportar una línea por script.
- 4444 y 4445 solo en 127.0.0.1. Nunca exponerlos por túnel.

## Hallazgos del inventario
1. Infinity YA existe: `~/Enpresa-O/01_IA_Internas/Infinity/` (run_server.sh→4444 llama, run_ui.sh→4445, mcp/auto_controller.sh y mcp_controller.sh, studio/ taller/ media/ server.py→4445, frontend/app.py). Es la base: NO crear otro servidor.
2. Duplicado creado por Claude: `~/01_IA_Interna/infinity/` (inf.py, start.sh, inf-conexion.sh, repo infinity-puente). Integrar lo útil (chat Termux, inf-conexion) en Infinity y borrar esa carpeta al final.
3. Dos copias viejas: `01_IA_Internas/.backup/Infinity_20261127_014402` y `_015103`. Borrar tras confirmar con el usuario.
4. RESURRECCIÓN: `~/.kdf-studio/vault/kdf_immortal_vault/kdf_resurrect_engine.py` (+ reconnect_vpn.sh) y `~/Enpresa-O/05_Boveda_y_Documentacion/.kdf_backup/*` pueden revivir servidor_eterno. Desactivar PRIMERO, antes de borrar nada. Revisar también `kdf-auto-start` (sale como job al abrir Termux).
5. Config de clientes con puertos viejos: `~/.gemini/settings.json` y `~/.gemini/antigravity-cli/settings.json` → apuntar a 4444. `~/scripts_instalacion/{install_agy_py,merge_gemini_settings,merge_settings}.py` reinyectan la config vieja → borrar.
6. `servidor_eterno` aún existe en `~/Enpresa-O/04_Ordenador_y_Sistema/servidor_eterno/` y `Sistema_Enpresa_O/servidor_eterno/` (~30 archivos con 8888/4250/5000). Quitar tras migrar lo que sirva.
7. `~/Enpresa-O/04_Ordenador_y_Sistema/scripts/` tiene ~25 scripts con puertos viejos (chat_local.py, control.sh, guardian.sh, iniciar_gemma.sh, kdf_server_5000.sh, kdf_protocol_engine.py, kdf_studio_cli.sh, startup_sequence.sh, security_functions.sh, setup_kdf_studio.sh, para-kadafi.sh, etc.). Clasificar cada uno: MIGRAR / BORRAR.
8. Otros con puertos viejos: `01_IA_Internas/KDF-MediaStudio/*.json`, `KDF_AI_Studio_Suite/*/main.py` (8888), `03_Proyectos_y_Codigo_Apps/KDF-MediaStudio/{build_apk.sh,engine/media_engine.py}`, `Infinity/frontend/static/script.js` (5000: confirmar si es el puerto de la UI).
9. `.bashrc`: el alias `off` (→ kdf-off) choca con la función `off()` nueva (posible error de sintaxis). Hacer `unalias off` antes de definirla, y migrar kdf-banner/_kdf_port_color.

## Orden de trabajo
0. Desactivar resurrección (punto 4). Parar procesos y confirmar puertos libres.
1. Tabla: script | puerto | qué hace | atajo | MANTENER / MIGRAR / BORRAR. Esperar OK del usuario.
2. Comandos: `Infinity` (arranca run_server.sh + run_ui.sh + lo que Infinity necesite) y `off` (apaga todo, incluido cloudflared). Al abrir Termux arrancan solos los servidores necesarios.
3. Chat en Termux estilo Antigravity/Claude Code con nombre Infinity, con herramientas, skills y MCP, hablando con 4444. El 4445 expone las mismas funciones.
4. Modos: `offline` = llama local; `online` = modelos externos por red. La memoria vectorial es siempre la local.
5. Migración script por script: repuntar a 127.0.0.1:4444 → crear el nuevo dentro de Infinity → probar → borrar el viejo y su atajo → reportar.
6. Clientes (Gemini, Antigravity, Claude Code, Copilot, OpenAI) → 4444.
7. Cierre: buscar 5000/8888/4250/4251 fuera de .git = 0; sin atajos rotos; árbol final; prueba completa (chat Termux y 4445, offline y online); borrar `~/01_IA_Interna`; commit.
