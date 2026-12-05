# Plan de fusión de `fusion.json` en Infinity Studio

## Límites de implementación

- Studio sigue siendo el hub de Infinity en el servicio registrado actual (4443); no se crea otro servidor para Infinity ni se cambian puertos.
- Se reutilizan los servicios registrados para Infinity (4445), Taller (4442), Media (4447), Archivos (4450), MCP (4451) y Alpha (4454).
- No se implementan cifrado, bóveda, almacenamiento de credenciales, comandos de shell arbitrarios, flasheo, bypass ni operaciones destructivas automáticas.
- Los estados de la interfaz distinguen funciones existentes, parciales, planeadas y excluidas. La presencia de una referencia en otro repositorio no implica que su función esté conectada.

## Fases

1. **Base verificada:** mantener constructor Android/Web, editor, compilación condicional, motor cognitivo y los módulos que ya están registrados. La interfaz muestra el mapa de servicios y el estado de integración.
2. **Studio Core (en curso):** editor de proyectos generados con validación YAML y respaldo confirmado; consola de tareas fijas para inspección, validación estática y estado Git; catálogo MCP filtrable desde el servicio existente 4451. El workspace de repositorios, diff y ejecución MCP desde Studio siguen pendientes.
3. **Studio AI:** generador Compose/Web con preview y diff; usar el orquestador, RAG, chat y voz de Infinity; sumar traducción opcional con revisión.
4. **Media y dispositivos:** consumir los trabajos reales de Media y diagnóstico de Taller; integrar capas, cámara o vídeo solo cuando el backend y los permisos existan.
5. **Extensiones y nube:** completar temas, plugins, sandbox y conectores externos opcionales. Toda escritura, instalación, publicación o cambio de dispositivo requiere revisión/confirmación.

## Interfaz añadida

El dashboard Fusion de Studio agrupa Core, AI, Media, System, Extensions y Cloud; permite filtrar cada área, ver prioridad y estado, consultar fases y abrir los servicios existentes. La interfaz presenta acciones por objetivo y resultados legibles, no archivos ejecutables como herramientas. Incluye el catálogo MCP de solo lectura. La fuente estructurada es `fusion_plan.json`, servida por la API actual de Studio.

## Registro de estado

La matriz completa, incluyendo descripciones por función y mapa de servicios, está en [`fusion_plan.json`](fusion_plan.json). Las capacidades con estado `planned` no se presentan como ejecutables. Facturación/licencias queda fuera del alcance inicial.
