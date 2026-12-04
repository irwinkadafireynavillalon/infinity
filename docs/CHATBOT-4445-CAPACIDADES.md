# Chatbot Infinity · puerto 4445

## Capacidades ya disponibles en el código

- Conversación con historial, respuestas Markdown y selección automática de modelo local.
- Proveedor remoto ChatGPT mediante autorización explícita del usuario y credenciales locales.
- RAG vectorial, memoria y búsqueda de archivos del workspace.
- Búsqueda web, lectura de URL públicas, lectura de PDF con texto, DOCX, PPTX, TXT, Markdown, CSV, JSON, XML y HTML, y descarga explícita de URL.
- Voz a texto y texto a voz mediante navegador y endpoints locales.
- Conexiones MCP, catálogo de Skills, extensiones y automatizaciones.
- Temas KDF globales y fondos compartidos entre interfaces web.
- Historial de conversación y controles para copiar y reproducir respuestas.

## Integración de adjuntos y multimedia en el chat

- Selección múltiple de hasta 10 archivos antes de escribir la indicación.
- Vista previa de imágenes, tarjetas de archivos, eliminación individual y botón para quitar todos.
- Límite de 15 MiB por archivo y 50 MiB por conjunto para proteger la memoria de móviles.
- Extracción de texto de cada documento adjunto antes de enviarlo al modelo.
- Análisis de varias imágenes adjuntas, una por una, desde el mismo mensaje.
- Creación de imágenes y vídeos desde el prompt del chat.
- Edición de imágenes y clips adjuntos desde el mismo chat.
- Infinity Media se inicia bajo demanda mediante `POST /media/ensure`; no se carga siempre al arrancar el chatbot.
- Los resultados multimedia aparecen dentro de la conversación y pueden descargarse.
- Identidad visual con emblema vectorial Infinity y acabado bimetálico KDF (oro, plata, obsidiana y violeta).

## Límites que no deben confundirse con funciones terminadas

- En una operación de edición/generación con referencias, el motor actual recibe una imagen base; el análisis visual sí recorre todas las imágenes adjuntas. La composición de múltiples referencias para una sola generación queda pendiente.
- La edición de vídeo local con FFmpeg no equivale a generación o edición generativa con IA. La generación con IA depende de que haya un proveedor multimedia configurado.
- El chat todavía no incorpora un entorno general y aislado de ejecución de Python/código ni un sistema completo de exportación de archivos como el análisis de datos de ChatGPT.
- No se ha implementado control gráfico del dispositivo (Computer Use) ni se pueden importar automáticamente las herramientas privadas de ChatGPT.
- La sintaxis JavaScript del chatbot fue comprobada después de los cambios. Falta validar arranque de Media, adjuntos, generación y edición en un dispositivo real. Los últimos trabajos de GitHub Actions no ejecutaron pasos: el runner terminó con `runner_id=0`.

## Validación en dispositivo

Actualizar `main`, ejecutar el instalador de Termux y comprobar:
1. Seleccionar 10 archivos, quitar uno y confirmar que las miniaturas/nombres aparecen antes de escribir.
2. Enviar varios documentos y verificar que el contenido extraído llega al modelo.
3. Adjuntar varias imágenes y pedir un análisis conjunto.
4. Crear una imagen y un vídeo sin salir del chat.
5. Adjuntar una imagen y solicitar una edición; comprobar que el resultado se muestra y descarga.
