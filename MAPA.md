# MAPA de Enpresa-O (KDF-LX-AO)

Generado automáticamente en cada guardado. La lógica fija está en LOGICA.md.

## Carpetas
- .auditoria_20261128_211653/  (6 archivos)  
- 01_IA_Interna/  (0 archivos)  
- 01_IA_Internas/  (264 archivos)  .backup, Definitivo, Infinity, KDF-MediaStudio, KDF_AI_Studio_Suite, local_ai, orchestrator
- 03_Proyectos_y_Codigo_Apps/  (1439 archivos)  Camara-GitHub, KDF-Ecosystem, KDF-MediaStudio, KDF-Nexus-Fusion-AIStudio, KDF-StressLab, KDF-Studio-Tools, KDF-Tools, KD
- 04_Ordenador_y_Sistema/  (68 archivos)  Herramientas_Termux, Sistema_Enpresa_O, scripts, servidor_eterno, utilidades_servidor
- 05_Boveda_y_Documentacion/  (3 archivos)  .kdf_backup
- android/  (3 archivos)  KDF-STUDIO
- config/  (4 archivos)  
- static/  (14 archivos)  icons
- templates/  (2 archivos)  

## Servicios y puertos de Infinity
- taller: 4442
- studio: 4443
- server: 4444
- ui: 4445
- api: 4446
- media: 4447
- memory: 4448
- termux-mcp: 8080

## Scripts del núcleo
- 01_IA_Internas/Infinity/backup.sh  backup.sh - incremental backup of the Infinity project
- 01_IA_Internas/Infinity/bashrc_infinity.sh  >>> infinity
- 01_IA_Internas/Infinity/encender.sh  encender.sh - atajo para iniciar servicios de Infinity vía MCP
- 01_IA_Internas/Infinity/run_api.sh  run_api.sh - lanza la API FastAPI del chatbot/orquestador en el puerto 4446
- 01_IA_Internas/Infinity/run_media.sh  run_media.sh - lanza Media (Imagen y Video) en el puerto 4447
- 01_IA_Internas/Infinity/run_memory.sh  run_memory.sh - lanza Memoria (200 MB FTS5) en el puerto 4448
- 01_IA_Internas/Infinity/run_server.sh  run_server.sh - arranca llama-server nativo de Termux en el puerto 4444
- 01_IA_Internas/Infinity/run_studio.sh  run_studio.sh - lanza Studio (Android / CLIs) en el puerto 4443
- 01_IA_Internas/Infinity/run_taller.sh  run_taller.sh - lanza Taller (Reparación / ADB / Fastboot) en el puerto 4442
- 01_IA_Internas/Infinity/run_ui.sh  run_ui.sh - lanza la interfaz web de Infinity en el puerto 4445
- 01_IA_Internas/Infinity/validate.sh  validate.sh – verifica sintaxis y corrige errores en los scripts del proyecto Infinity
- 01_IA_Internas/Infinity/mcp/auto_controller.sh  auto_controller.sh - verifica y levanta automáticamente todos los servicios de Infinity
- 01_IA_Internas/Infinity/mcp/mcp_controller.sh  mcp_controller.sh - controla los servicios de Infinity
- 01_IA_Internas/Infinity/taller/update_weekly.sh  Infinity - Weekly data updater for Taller and Orchestrator (200 MB)

## Módulos Python del núcleo (funciones y clases)
- 01_IA_Internas/Infinity/__init__.py: -
- 01_IA_Internas/Infinity/placeholder_llama_server.py: ChatRequest, chat
- 01_IA_Internas/Infinity/automation/__init__.py: -
- 01_IA_Internas/Infinity/automation/engine.py: _load_tasks, _save_tasks, list_tasks, run_task
- 01_IA_Internas/Infinity/chatbot/terminal.py: modo, salud, estado, nube_activa, banner, ejecutar, guardar, comando, preguntar, main
- 01_IA_Internas/Infinity/chatbot/agents/agent_editor.py: -
- 01_IA_Internas/Infinity/chatbot/agents/agent_embeddings.py: _fallback_embedding, embed_texts, embed
- 01_IA_Internas/Infinity/chatbot/agents/agent_inference.py: chat
- 01_IA_Internas/Infinity/chatbot/agents/agent_rag.py: rag_query
- 01_IA_Internas/Infinity/chatbot/api/app.py: ChatRequest, EmbedRequest, RAGQueryRequest, chat_endpoint, embed_endpoint, health, rag_query_endpoint
- 01_IA_Internas/Infinity/frontend/__init__.py: -
- 01_IA_Internas/Infinity/frontend/app.py: _current_loaded_model, _ensure_model_loaded, _workspace_search, root, list_models, get_settings, update_settings, chat, create_embeddings, rag_ingest, rag_query, rag_stats, memory_add, memory_query
- 01_IA_Internas/Infinity/herramientas/mapa.py: leer, recorrer, descripcion, main
- 01_IA_Internas/Infinity/herramientas/revisor.py: p, corto, archivos, sintaxis, sintaxis_lista, ocultos, puertos, bloque, main
- 01_IA_Internas/Infinity/libs/__init__.py: -
- 01_IA_Internas/Infinity/libs/model.py: load_model, get_llama
- 01_IA_Internas/Infinity/libs/nube.py: _env, _pedir, insertar, consultar, bitacora, recordar, buscar_texto, sincronizar
- 01_IA_Internas/Infinity/libs/orchestrator_router.py: _available_models, select_embedding_model, select_model_for_prompt
- 01_IA_Internas/Infinity/media/__init__.py: -
- 01_IA_Internas/Infinity/media/server.py: MediaRequest, _decode_base64_image, _add_vignette, _apply_tint, _apply_sepia, _apply_bokeh_portrait, _apply_anime_style, _apply_studio_hdr, _compose_from_source, _plan_ops_with_llm, _apply_prompt_edits, _generate_from_scratch, _google_keys, _openai_key
- 01_IA_Internas/Infinity/memory/__init__.py: -
- 01_IA_Internas/Infinity/memory/api.py: AddDocRequest, SearchRequest, add_doc, search_docs, health
- 01_IA_Internas/Infinity/memory/memory.py: _init_db, _prune_if_oversize, _sanitize_fts_query, add_document, search, list_documents, count_documents
- 01_IA_Internas/Infinity/observability/__init__.py: -
- 01_IA_Internas/Infinity/observability/log.py: record_event, get_observability_snapshot
- 01_IA_Internas/Infinity/studio/server.py: AndroidAppRequest, home, list_tools, create_app, health
- 01_IA_Internas/Infinity/studio/api/__init__.py: -
- 01_IA_Internas/Infinity/taller/server.py: DeviceRequest, home, list_tools, flash_device, health
- 01_IA_Internas/Infinity/taller/api/__init__.py: -

## Herramientas y skills registrados
- skills: agentstack-wrapper, dse-loop, gcs-security-assessment, google-cloud-storage-basics, google-cloud-storage-bucket-architect, google-cloud-storage-diagnostic, google-cloud-storage-fuse, google-cloud-storage-okf, google-cloud-storage-okf-bucket, media-edition
- herramientas: __pycache__, mapa.py, revisor.py
- studio/tools: 
- taller/tools: 

## Atajos de Termux
- Infinity - enciende todo y abre KDF-LUX CLI
- off - guarda y apaga todo
- inf-unlock / inf-lock - desbloquear o bloquear Infinity para editarlo
- cambiar-config <archivo> - editar un archivo bloqueado y volver a bloquearlo
- atajos - muestra esta lista
