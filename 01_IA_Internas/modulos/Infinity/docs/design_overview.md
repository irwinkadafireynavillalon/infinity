# Infinity Orchestrator – Full Design Overview

## High‑level Architecture
```
Infinity/                     # Root orchestrator (cerebro)
├─ libs/                     # Core Python library (model loading, inference, embeddings)
│   └─ __init__.py
│   └─ model.py              # llama‑cpp wrapper, selects $LLAMA_MODEL from models/
│   └─ embed.py
│   └─ rag.py                # thin RAG wrapper that uses the vector store
│   └─ utils.py
├─ vector_store/              # Simple FAISS‑based store (can be swapped for Milvus, Qdrant…)
│   └─ __init__.py
│   └─ store.py
├─ observability/            # Logging & health‑check utilities
│   └─ __init__.py
│   └─ log.py
│   └─ health.py
├─ memory/                    # SQLite memoisation of recent chats / context
│   └─ __init__.py
│   └─ memory.py
├─ automation/               # Tiny cron‑like scheduler (uses Termux `schedule` tool)
│   └─ __init__.py
│   └─ scheduler.py
├─ media/                    # **Image & Video server** (ffmpeg + AI tools)
│   ├─ __init__.py
│   ├─ server.py            # FastAPI app exposing /generate‑image, /edit‑image, /generate‑video, /edit‑video
│   └─ tools/               # wrappers around ffmpeg, img2img, video‑2‑video models
├─ studio/                   # **Android‑App studio**
│   ├─ __init__.py
│   ├─ tools/               # kotlin, java, antigravity‑cli, gemini‑cli, copilot‑cli, claude‑code, etc.
│   └─ server.py            # FastAPI exposing /create‑android‑app, /build‑apk, /run‑cli
├─ taller/                   # **Repair & flashing toolbox**
│   ├─ __init__.py
│   ├─ tools/               # scripts for fastboot, adb, FRP bypass, IMEI change, brick recovery
│   └─ server.py            # FastAPI exposing /flash‑device, /unlock‑bootloader, /bypass‑frp
├─ chatbot/                  # Existing chatbot (llama‑cpp) – unchanged
│   ├─ api/app.py           # /chat, /embed, /rag/query (already present)
│   └─ agents/*.py
├─ mcp/                      # Multi‑Component‑Processor controller
│   └─ mcp_controller.sh    # start/stop any component (server, api, studio, taller, media)
├─ run_server.sh             # launches llama‑cpp on $LLAMA_MODEL (port 4444)
├─ run_studio.sh             # launches Studio FastAPI (port 4443)
├─ run_taller.sh             # launches Taller FastAPI (port 4442)
├─ run_media.sh              # launches Media server (port 4447 – you can change)
├─ mode_switch.sh            # toggles KDF_AI_MODE=offline|online (affects which tools are enabled)
├─ backup.sh                 # timestamped incremental backup of the whole Infinity tree
├─ requirements.txt          # python deps (fastapi, uvicorn, llama‑cpp‑python, faiss‑cpu, ffmpeg‑python, etc.)
└─ README.md                # usage instructions (already created)
```

## Key Concepts
- **Port mapping**
  - Chatbot (llama‑cpp) – **4444**
  - Studio – **4443**
  - Taller – **4442**
  - Media (image/video) – **4447** (you can expose it on any port you prefer)
- **Environment variables**
  - `LLAMA_MODEL` – path to the GGUF model; defaults to the first file in `models/Modelos_GGUF/`
  - `KDF_AI_MODE` – `offline` (local only) or `online` (allows remote API calls, firmware downloads, etc.)
- **MCP controller** can start/stop each component independently:
  ```bash
  ./mcp/mcp_controller.sh start api      # FastAPI chatbot
  ./mcp/mcp_controller.sh start studio   # Android studio tools
  ./mcp/mcp_controller.sh start taller   # Repair toolbox
  ./mcp/mcp_controller.sh start media    # Image/video AI server
  ```
- **Observability** – all components use the same logger (`observability.log`) and expose `/health` endpoint.
- **Backup** – `backup.sh` captures the whole project (including the 200 MB `taller/tools` folder) before any major change.

## Next Implementation Steps (you can approve or tweak)
1. **Create the `media/` package** with a minimal FastAPI skeleton for image/video generation (uses `ffmpeg-python` and any diffusion model you place in `models/`).
2. **Populate `studio/tools/`** with placeholder wrappers that call the installed CLIs (`antigravity-cli`, `gemini-cli`, etc.).
3. **Populate `taller/tools/`** with a set of curated Termux scripts (flash, adb, FRP bypass).  A 200 MB directory is already reserved for these scripts.
4. **Extend `requirements.txt`** to include `faiss-cpu`, `ffmpeg-python`, `pydantic`, `uvicorn[standard]`.
5. **Add health endpoints** to each FastAPI app (`/health` returns JSON with status and mode).
6. **Update `mcp_controller.sh`** to recognise the new `media` service.
7. **Create `run_media.sh`** similar to the other launch scripts.
8. **Document everything** in the README (already started, we will extend it).

If this design looks good, I will start creating the directories and the placeholder files for **media**, **studio/tools**, **taller/tools**, and the updated scripts. Let me know if you want any adjustments before I proceed.
