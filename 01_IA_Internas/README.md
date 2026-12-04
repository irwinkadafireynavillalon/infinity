# 01_IA_Internas — Arquitectura Organizada (KDF-LX-AO)

Motor principal: **LLaMA** (`llama-server` / `llama-cpp-python`) + **Python** (FastAPI / Uvicorn / biblioteca estándar).

## Instalación rápida en Android / Termux

Desde la raíz del repositorio:

```bash
bash install-termux.sh
```

Para preparar una identidad SSH local de GitHub (la clave privada no se sube al repositorio):

```bash
bash setup-github-ssh.sh
```

Añade la clave pública mostrada en GitHub → Settings → SSH and GPG keys. Después puedes clonar el repositorio privado con:

```bash
git clone git@github.com:irwinkadafireynavillalon/infinity.git
cd infinity
bash install-termux.sh
```

El instalador prepara paquetes nativos, librerías Python, MCP local y servicios principales. No instala ni publica claves privadas.

## Estructura principal

```text
01_IA_Internas/
├── models/                     # Modelos GGUF locales (Modelos_GGUF/)
└── modulos/
    ├── Servidor/               # Núcleo de red: LLaMA (:4444), derivados (:4442-4448) y MCP (:8080)
    │   ├── llama/              # Puerto 4444: run_server.sh, placeholder_llama_server.py, chat_local.py
    │   ├── ui/                 # Puerto 4445: app.py, infinity_core.py, run_ui.sh, static/, templates/
    │   ├── api/                # Puerto 4446: app.py, run_api.sh
    │   ├── mcp/                # Puerto 8080: run_mcp.sh, mcp_server_fallback.py, mcp_controller.sh, auto_controller.sh, encender.sh
    │   ├── lanzadores/         # Puertos 4442, 4443, 4447, 4448 + backup.sh + validate.sh
    │   ├── config/             # config.yaml, .env, requirements.txt, pyproject.toml
    │   ├── scripts/            # Scripts de operación del servidor
    │   ├── utilidades_servidor/# Monitoreo, diagnóstico y perfiles
    │   └── logs/               # Registros de servicios
    ├── Infinity_Chatbot/       # Agentes, libs (model/nube/router), ia_locales, audio_voz, skills
    ├── Media/                  # Puerto 4447: server.py, outputs/, modelos_vision/, vision_studio/
    ├── Memoria/                # Puerto 4448: api.py, memory.py (FTS5), vector_store/, biblioteca/, prisma/
    ├── Seguridad/              # seguridad/, verificacion/, observability/, scripts/, tests/
    ├── Sistema/                # configuracion.py, comite_agentes/, orquestador/, automation/, espacio_trabajo/, instalacion/, respaldos/
    ├── Studio/                 # Puerto 4443: server.py, api/, tools/, suite/, apk/, scripts/
    ├── Taller/                 # Puerto 4442: server.py, api/, tools/, herramientas/, scripts/
    └── Terminal/               # terminal.py, bashrc_infinity.sh, Herramientas_Termux/, scripts/
```

## Mapa de Puertos

| Servicio | Puerto | Ubicación |
|---|---|---|
| Taller (ADB/Fastboot/Diagnóstico) | `4442` | `modulos/Taller/server.py` / `modulos/Servidor/lanzadores/run_taller.sh` |
| Studio (Apps Android / APK) | `4443` | `modulos/Studio/server.py` / `modulos/Servidor/lanzadores/run_studio.sh` |
| **LLaMA Local (Principal)** | `4444` | `modulos/Servidor/llama/run_server.sh` |
| **UI / Orquestador Web** | `4445` | `modulos/Servidor/ui/run_ui.sh` (`app.py` / `infinity_core.py`) |
| API FastAPI (Chat/Embed/RAG) | `4446` | `modulos/Servidor/api/run_api.sh` |
| Media (Imagen / Video) | `4447` | `modulos/Media/server.py` / `modulos/Servidor/lanzadores/run_media.sh` |
| Memoria (FTS5 200 MB) | `4448` | `modulos/Memoria/api.py` / `modulos/Servidor/lanzadores/run_memory.sh` |
| **MCP (termux-mcp / puente Python)** | `8080` | `modulos/Servidor/mcp/run_mcp.sh` |

## Comandos rápidos

```bash
# Encender todos los servicios (MCP 8080, LLaMA 4444 y derivados)
bash ~/KDF-LX-AO/01_IA_Internas/modulos/Servidor/mcp/encender.sh

# Iniciar o detener un servicio individual
bash ~/KDF-LX-AO/01_IA_Internas/modulos/Servidor/mcp/mcp_controller.sh start mcp
bash ~/KDF-LX-AO/01_IA_Internas/modulos/Servidor/mcp/mcp_controller.sh start server
bash ~/KDF-LX-AO/01_IA_Internas/modulos/Servidor/mcp/mcp_controller.sh stop all

# Validar sintaxis de todos los módulos Python y Bash
bash ~/KDF-LX-AO/01_IA_Internas/modulos/Servidor/lanzadores/validate.sh
```
