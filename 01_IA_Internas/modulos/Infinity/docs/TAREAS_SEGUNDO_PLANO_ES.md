# Tareas persistentes y segundo plano

`task_queue.py` agrega una cola SQLite por dispositivo. Las tareas quedan registradas con ID, herramienta, argumentos, estado, fechas y resultado. El worker se inicia al arrancar el servicio Infinity y retoma las tareas que siguen en cola. Ejecuta el runtime allowlisted fuera del ciclo de petición HTTP y se detiene de forma controlada al cerrar el servidor.

## Estados

- `queued`: esperando worker.
- `running`: ejecución en curso.
- `completed`: herramienta ejecutada y verificada.
- `needs_attention`: refutación fallida o interrupción por reinicio.
- `awaiting_approval`: una herramienta futura puede detenerse por permisos.
- `cancelled`: cancelada antes de iniciar.

Si el proceso se reinicia mientras una tarea estaba ejecutándose, se marca `needs_attention`; no se repite automáticamente una acción potencialmente no idempotente.

## API y eventos

- `POST /agent/tasks`: encola una tarea.
- `GET /agent/tasks`: lista tareas recientes y salud del worker.
- `GET /agent/tasks/{task_id}`: consulta estado/resultado.
- `POST /agent/tasks/{task_id}/cancel`: cancela si aún está en cola.
- `WS /ws/tasks`: transmite snapshots de estado para interfaces en tiempo real.

El chat encola compilaciones APK, creación de proyectos Android y trabajos multimedia de imagen/vídeo/análisis explícitamente solicitados; las consultas rápidas de lectura siguen ejecutándose en la misma petición. El proceso del servidor debe permanecer activo para que el worker continúe; Android puede suspender o terminar Termux, por lo que la persistencia permite recuperar estado, no garantiza ejecución tras la muerte del proceso. La integración de un servicio foreground nativo y Termux:Boot sigue pendiente.


## Voz y permisos

La interfaz solicita permiso de micrófono con `getUserMedia`, usa cancelación de eco/supresión de ruido/ganancia automática y graba con `MediaRecorder`. La transcripción se envía por fragmentos binarios a `WS /ws/voice`; si el WebSocket falla, conserva el fallback HTTP `POST /voice/transcribe`. La respuesta de voz usa `POST /voice/speak` y reproduce WAV en el navegador o usa `termux-tts-speak` cuando el motor devuelve reproducción en dispositivo.

Esto no elude permisos: el navegador debe conceder micrófono mediante gesto del usuario. Para APK/WebView se debe declarar RECORD_AUDIO y conceder el permiso nativo en tiempo de ejecución, además de atender `WebChromeClient.onPermissionRequest`. La transcripción WebSocket actual entrega resultado final, no parciales en vivo.
