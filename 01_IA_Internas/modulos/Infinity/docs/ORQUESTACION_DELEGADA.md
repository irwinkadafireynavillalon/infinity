# Orquestación delegada de Infinity

## Preferencias operativas persistentes

- Codex actúa principalmente como orquestador general de Infinity: recibe la tarea, selecciona ejecutores, delega, integra resultados y comunica un resumen.
- Las pruebas, revisiones y diagnósticos deben ejecutarse mediante un agente o herramienta independiente cuando haya uno disponible. Codex coordina y no repite manualmente la misma validación.
- Antes de delegar, consultar el inventario, LearningStore y EvidenceStore para reutilizar resultados anteriores.
- Usar las skills relevantes y descubrir herramientas MCP disponibles; confirmar capacidades reales antes de invocarlas.
- Mantener Infinity como único cerebro central y su API registrada como único camino de inferencia para sus módulos. No iniciar motores paralelos.
- Priorizar ejecución local y sin cargos. No modificar GitHub, ramas, submódulos ni publicar cambios.
- Antes de cambiar un archivo existente, crear una copia de respaldo local y conservar cambios preexistentes. No eliminar módulos o datos.
- Registrar por fase archivos, dependencias, versiones, servicios, puertos, endpoints, resultados y pendientes en EvidenceStore y en la documentación/inventario central.
- LearningStore conserva métricas operativas, sin prompts. EvidenceStore conserva evidencias verificables; distinguir hallazgos comprobados de hipótesis y no registrar credenciales.
- Si un ejecutor falla, revisar su resumen, delegar una corrección y solicitar validación independiente antes de aceptar el resultado.

## Arquitectura que se conserva

Respetar la arquitectura original documentada en `Sistema/docs/DOCUMENTO_MAESTRO_ANC_2026.md` y `docs/HISTORIAL_INFINITY.md`: `configuracion.py`, `ia_locales/`, `orquestador/`, `comite_agentes/` y módulos restantes; cerebro central Infinity; modelos locales/remotos seleccionados centralmente; funcionamiento local sin Internet; LearningStore, EvidenceStore, inventario central, MCP, GitHub solo como código/versiones y Google Drive para archivos; Supabase como infraestructura complementaria. No rediseñar desde cero ni duplicar motores existentes.


## Revisor OpenClaw local

- Alpha expone `POST /api/review`; Infinity ofrece `alpha.openclaw_review` para enviar texto de hasta 12 000 caracteres al revisor.
- OpenClaw 2026.12.3 y Node 26.14.0 se ejecutan desde `.tools/openclaw-termux`, sin iniciar Gateway.
- La configuración limita el proveedor a la API local de Infinity (`127.0.0.1:4444`), desactiva herramientas, plugins, navegador y telemetría, y no entrega respuestas a canales.
- Las revisiones pueden persistir en el estado de sesión local de OpenClaw. No enviar credenciales ni datos sensibles.
- Una auditoría independiente confirmó instalación y configuración. El smoke test HTTP de Alpha detectó que `agent exec` falla antes de la inferencia por un bloqueo SQLite de mantenimiento cuyo PID no es visible en este entorno Termux; Alpha responde 502. No se eliminó ningún bloqueo o base de datos. El funcionamiento de extremo a extremo sigue pendiente de una vía soportada para SQLite/ownership.
