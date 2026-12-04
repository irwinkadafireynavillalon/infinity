# Integración de repositorios externos en INFINITY

> **Mapa vivo de integración.** Registra qué repositorios se conservan, qué capacidades se rescatan, dónde se integran y qué bloquea su aprobación. Actualizarlo con cada avance; no borrar decisiones históricas.

**Fecha de corte:** 2026-12-04  
**Rama de trabajo:** main  
**Producto final:** INFINITY, un único cerebro/orquestador y una familia coherente de módulos y aplicaciones.

## 1. Visión de producto terminado

Infinity será la entrada única del ecosistema. El chatbot del puerto 4445 coordinará agentes, modelos locales/remotos, memoria/RAG, MCP, Skills y herramientas; admitirá texto y voz (voz a texto y reproducción de respuestas), y delegará creación/edición de imágenes y vídeo a motores locales o remotos según las capacidades reales del dispositivo.

Studio, Taller/Tools, Media, Seguridad, Sistema, Archivos y las aplicaciones de usuario tendrán interfaces coherentes, adaptables a teléfono, tableta y computadora. Las funciones se activarán según plataforma, permisos, hardware, conectividad y dependencias presentes. Una función no se anunciará como disponible si solo tiene una pantalla, un botón sin acción o una respuesta simulada.

El catálogo del servidor publicará únicamente aplicaciones con artefacto real, estado listo y publicación explícita. Los proyectos incompletos, ejemplos y prototipos no aparecerán como aplicaciones instalables.

## 2. Arquitectura de Infinity que se debe respetar

La fuente de verdad es 01_IA_Internas/modulos/Infinity/registry.json junto con docs/HISTORIAL_INFINITY.md. No reintroducir servicios duplicados ni reasignar puertos por conveniencia.

| Puerto | Servicio | Responsabilidad |
|---|---|---|
| 4442 | Taller | Herramientas, diagnósticos y operaciones autorizadas |
| 4443 | Studio | Desarrollo, creación de aplicaciones y proyectos |
| 4444 | Inferencia | Motor local Llama / modelos |
| 4445 | Infinity | Chat, cerebro y punto de entrada |
| 4447 | Media | Generación y edición de imagen/vídeo |
| 4448 | Seguridad | Seguridad, auditoría y observabilidad |
| 4449 | Sistema | Automatización y gestión del sistema |
| 4450 | Archivos | Archivos y documentos |
| 4451 | MCP | Catálogo y conexión MCP/Skills/Tools |
| 8080 | termux-mcp externo | No modificar, iniciar ni detener desde Infinity |

Memoria, RAG, embeddings, agentes, automatización y observabilidad compartida deben integrarse en el núcleo o en los propietarios ya declarados; no crear otra memoria u orquestador paralelo. Los módulos locales deben conservar el vínculo a loopback y sus verificaciones de salud.

## 3. Repositorios que se conservan como fuentes

| Repositorio GitHub | Uso previsto en Infinity | Estado |
|---|---|---|
| Lux (KDF-LuX) | Chat/orquestación, conversación, voz, aceleración, protección de dispositivo, comentarios de mejora y componentes de interfaz | Revisar y rescatar; conservar |
| KDF-STUDIO-TOOLS | Interfaz Compose de Studio, pantallas del orquestador, componentes, botones, laboratorio y paneles de herramientas | Revisar y rescatar; conservar |
| KDF-Tools (Herramientas KDF) | Interfaces web y herramientas para Studio, asistente, launcher, navegador, optimización, seguridad y mapas; scripts y documentación de medios | Revisar seguridad/funcionalidad; conservar |

**Regla de integración:** reutilizar los componentes útiles, no copiar aplicaciones completas ni duplicar servicios. Adaptar nombres, navegación, tema, accesibilidad, tamaños y estados al módulo de Infinity.

## 4. Fusiones solicitadas

### 4.1 Launcher unificado

**Fuentes:** Launcher-KDF + Laucher-LuX (el segundo nombre real está escrito así en GitHub).

- Base: pantallas Android/launcher y sistema visual de Launcher-KDF.
- Rescatar de Laucher-LuX: servicio de gestos configurables, HUD/píldora flotante, persistencia y arranque/watchdog.
- Resultado: una sola aplicación Launcher-LuX/KDF con navegación y preferencias unificadas.
- Pendiente: revisar permisos, consumo en segundo plano, accesibilidad y comportamiento real por fabricante; no asumir que todos los gestos funcionan en todos los dispositivos.

### 4.2 Studio creativo + idiomas

**Fuentes:** studio-ao-imagen + LinguaFlow.

- Studio-AO aporta gestor multi-proveedor (local, Gemini, Flux y servidor Stable Diffusion), fallback, generación texto-a-imagen e imagen-a-imagen, eliminación de fondo, upscale, inpainting, proyectos, personajes, caché, capas, edición, deshacer/rehacer e historial.
- LinguaFlow aporta tutor profundo, conversación de idiomas, reconocimiento de voz, síntesis de voz y pantallas contextuales.
- Resultado: una aplicación creativa y lingüística unificada, conectada con Studio/Media de Infinity sin crear un segundo chatbot central.
- Pendiente: normalizar proveedores y credenciales, aislar claves en almacenamiento seguro, comprobar fallback real y no copiar modelos grandes al repositorio.

### 4.3 Cámara unificada

**Fuentes:** infinity-cam + Camara.

- infinity-cam solo contiene un README de 14 bytes; no se encontró implementación funcional que fusionar.
- Camara aporta CameraX/Camera2, captura y vídeo, controles manuales, procesamiento OpenGL/GLSL, LUT 3D, AGSL, visión local, galería y aprendizaje de preferencias.
- Resultado: una sola Cámara Infinity basada en Camara, incorporada al catálogo cuando el paquete esté compilado y validado.
- Pendiente: verificar permisos, compatibilidad real del hardware/API, memoria, temperatura y funcionamiento en más de un dispositivo. No marcar como optimizado para todos los teléfonos basándose solo en el README.

### 4.4 Guardia + Optimización

**Fuentes:** Guardia + Optimizacion; aprovechar además componentes útiles de Kdf-Cloud, Qo, -ai y Hyper-remixntrenam83nto antes de retirar los repositorios redundantes.

- Guardia aporta el concepto de bóveda de memoria, reglas, notas, personas protegidas, amenazas y puntos de restauración; su orquestador Gemma incluye descargas de paquetes simuladas y endpoints de ejemplo que no deben anunciarse como funcionales.
- Optimizacion aporta interfaces y motores candidatos para DNS privado, antirrastreo, limpieza de URL, buscador OSINT/navegador y herramientas multimodales.
- Kdf-Cloud se llama realmente **Hyper-LuX A&O**: es una aplicación Android de seguridad/defensa/optimización, no una infraestructura cloud. Aporta candidatos como ThreatScanner, NetworkLeakDetector, AiSecurityAdvisor, CameraMonitor y pantallas de auditoría.
- Qo es otra suite Remix Hyper-LuX A&O y se solapa con Kdf-Cloud/Optimizacion.
- -ai aporta pantallas de seguridad, auditoría del sistema y privacidad; Hyper-remixntrenam83nto añade motores Gemma local, Google Drive y Studio.
- Resultado: una sola suite Guardia/Optimización de Infinity, con controles reales, estado verificable y permisos mínimos.
- Pendiente: separar código efectivo de simulaciones, verificar proveedores externos, eliminar cualquier clave expuesta antes de integrar y no ejecutar acciones privilegiadas/destructivas automáticamente.

## 5. Aplicaciones que requieren revisión individual

### Playbook-LuX — conversión de texto a audio

**Hallazgo:** la opción Loquendo implementada es un cliente HTTP para un servidor externo, no un motor Loquendo incluido dentro de la APK. La URL del servidor está vacía por defecto y debe configurarse con un endpoint accesible que devuelva bytes de audio compatibles.

**Correcciones realizadas en main el 2026-12-04:**
- app/src/main/java/com/example/util/TextFileExtractor.kt: eliminada la salida de relleno que se generaba cuando no se podía extraer el texto del documento. Ahora se muestra un error explícito.
- app/src/main/java/com/example/engine/TtsConverterEngine.kt: cada segmento debe devolver un archivo de audio válido; si el motor local o Loquendo falla, el trabajo muestra error y no se guarda un audiolibro silencioso. También se rechaza un capítulo sin segmentos.

**Pendiente de aprobación:** compilar, instalar y probar con un TXT/EPUB real en el dispositivo; probar una voz TTS local instalada; configurar y probar una URL Loquendo real compatible con POST JSON o GET; comprobar reproducción, persistencia y reanudación. La corrección de código aún no equivale a prueba de dispositivo.

### Navegación

**Fuente principal:** Navegacion (Remix Aegis CyberAI).

Aporta Explorer, búsqueda, comandos de voz, lector web, limpieza de URL, navegador y telemetría local, además de componentes DNS/privacidad y vault. Se considera una base visual y de funciones, no un producto terminado.

**Pendiente:** conectar búsqueda y navegación web reales, ciclo de vida de pestañas/historial/marcadores, permisos de micrófono/ubicación solo bajo demanda, lector accesible, manejo seguro de descargas, estados de red y pruebas en pantalla pequeña. Revisar cada afirmación de privacidad/antirrastreo: no afirmar que se oculta IP/MAC si la función solo muestra ajustes o consulta DNS.

### Teléfono-LuX

**Estado de revisión: NO APROBADO todavía.**

- La interfaz y varias pantallas están desarrolladas.
- En PhoneViewModel.startCall() inspeccionado se actualiza el estado interno de llamada, vibración, notificación y temporizador; no se observó una llamada real mediante TelecomManager/Intent.
- simulateIncomingCall() es una llamada de demostración.
- Parte de la telemetría (señal, latencia, jitter, MOS y pérdida de paquetes) se genera con valores aleatorios.
- Pendiente: implementar/verificar llamadas reales usando las API/roles del sistema, gestión de permisos y SIM, recepción de llamadas, registros, audio y grabación bajo consentimiento y conforme a las reglas locales; distinguir datos reales de demostraciones.

### Mensajes-LuX

**Estado de revisión: NO APROBADO todavía.**

- Tiene interfaz Compose, base Room, conversaciones, ajustes, detector de spam, mensajes programados y pantallas de seguridad.
- KdfMessagingRepository.sendMessage() inspeccionado guarda el mensaje en Room y reproduce un sonido; no transmite el SMS/RCS a un operador.
- sendVoiceRecording() inserta texto/transcripción predeterminada y duración, pero en el flujo inspeccionado no adjunta un archivo de audio real.
- Pendiente: envío/recepción SMS real, MMS, selección del rol de aplicación SMS y permisos en tiempo de ejecución, integración RCS solo si el sistema/proveedor lo admite, grabación/reproducción/adjuntos de voz reales, estados de entrega verídicos y pruebas en dispositivos. No mostrar SENT/entregado cuando solo se guardó localmente.

## 6. Repositorios identificados y limpieza solicitada

| Repositorio | Qué se encontró | Decisión |
|---|---|---|
| Lux-135mg | Solo README genérico de AI Studio; no hay app fuente identificable | Retirar cuando la limpieza de repositorios pueda ejecutarse |
| aO2 | Solo README genérico de AI Studio | Retirar cuando la limpieza pueda ejecutarse |
| infinity-cam | Solo README de 14 bytes, sin implementación | Integrar Cámara desde Camara; retirar redundancia si se confirma |
| Qo | Suite Android de seguridad/optimización Remix Hyper-LuX A&O | Extraer diferencias útiles hacia Guardia/Optimización y retirar |
| -ai | Suite Android Hyper A&O con auditoría, privacidad y pantallas de seguridad | Extraer diferencias útiles y retirar |
| Hyper-remixntrenam83nto | Suite Android Remix Hyper Alpha; contiene motores Gemma, Drive y Studio además de seguridad | Extraer diferencias útiles y retirar |
| infinity-puente | Tres archivos de inventario/estado de una estructura y puertos antiguos; no es un módulo operativo de la arquitectura actual | Obsoleto; eliminar |
| demo-repository | Repositorio de muestra de GitHub: README, página HTML y workflows de demostración | No integrar en Infinity; conservar sin asignarle funciones de producto |
| Kdf-Cloud | App Android Hyper-LuX A&O de seguridad/optimización; no es backend cloud | Fuente de funciones para Guardia/Optimización; conservar hasta extracción |
| Camara | Aplicación Android completa de cámara IA local | Fuente para Cámara Infinity |

**Bloqueo operativo de borrado:** la integración GitHub disponible en esta sesión permite leer/crear/actualizar/eliminar archivos y escribir en repositorios, pero no expone una operación de eliminación de repositorios completos. Por tanto, no se afirma que ningún repositorio haya sido borrado; se conserva el código fuente hasta completar integración y disponer de la operación de borrado de repositorios.

## 7. Prioridad de ejecución

1. **Núcleo e interfaces:** completar chatbot 4445 (voz de entrada/salida, botones y delegación), Studio 4443 y Taller 4442; usar KDF-STUDIO-TOOLS, KDF-Tools y Lux como fuentes, sin duplicar el cerebro.
2. **Aplicaciones fusionadas:** Launcher; Studio creativo + LinguaFlow; Cámara; Guardia + Optimización.
3. **Aplicaciones casi terminadas:** Playbook TTS/Loquendo; auditoría real de Teléfono y Mensajes; Navegación.
4. **Calidad de producto:** instalación multiplataforma y selección de dependencias por dispositivo; pruebas Android/tableta/escritorio; estados de salud; seguridad de credenciales; catálogo de solo releases listas.
5. **Limpieza:** retirar repositorios redundantes solo tras rescatar todo el código útil y verificar el repositorio destino.

### Chatbot 4445: voz de entrada y salida

- La UI ya utiliza SpeechRecognition/Web Speech cuando el navegador lo ofrece; como alternativa graba mediante MediaRecorder y envía el audio a /voice/transcribe para Whisper local.
- El botón “Escuchar” prioriza SpeechSynthesis del propio navegador y usa /voice/speak solo como respaldo.
- Se corrigió /voice/speak: genera una salida WAV única con Piper, valida cabecera RIFF/WAVE y entrega únicamente un archivo de audio real. Si solo está disponible termux-tts-speak, ya no devuelve su JSON como si fuera audio; explica que ese motor reproduce localmente y no entrega bytes al navegador.
- /voice/transcribe rechaza cargas de más de 25 MB; /voice/speak limita texto a 30.000 caracteres.
- La utilidad texto_a_voz.py conserva la opción termux-tts-speak para uso local, pero soporta modo solo_archivo para APIs de reproducción.
- Pendiente: verificar Piper real con modelo configurado, Whisper real desde Chrome/Termux y reproducción con audio en Android, tableta y escritorio. No confundir disponibilidad de Web Speech en un navegador con disponibilidad garantizada en todos los navegadores.

## 8. Cambios implementados en los módulos nativos de Infinity

### Studio (4443)
- Reemplazado el servidor de muestra por un panel web responsivo alineado con el sistema visual oro/plata/obsidiana/violeta de las fuentes KDF.
- GET /tools detecta plataforma, arquitectura, versión de Python, rutas de herramientas CLI y estado del Android SDK.
- POST /create-android-app ahora crea un esqueleto Android real en el workspace de usuario, con MainActivity Kotlin o Java, AndroidManifest, Gradle settings/build scripts, metadatos y README. Valida el nombre, el package y tamaño de código y no sobrescribe proyectos existentes.
- GET /projects lista los proyectos creados.
- El resultado indica explícitamente build_status=not_built: aún no compila, firma ni instala el APK.
- Nueva utilidad: 01_IA_Internas/modulos/Studio/tools/inspeccionar_entorno.py.

- POST /build ejecuta Gradle con --no-daemon --offline y timeout acotado, solo sobre un proyecto del workspace creado por Studio. Comprueba JDK, Gradle y SDK; devuelve el APK y los logs si realmente existe, o informa del fallo sin marcarlo como compilado.

### Taller / Tools (4442)
- Reemplazada la respuesta ficticia de flash-device status=ready por un endpoint seguro de diagnóstico de solo lectura.
- GET /diagnostics y /devices consultan adb devices, fastboot devices, termux-usb y la interfaz de red con timeout.
- /flash-device solo acepta info/diagnostics; cualquier operación de escritura o borrado devuelve HTTP 501 y explica que no está implementada.
- Interfaz web responsiva con disponibilidad de herramientas y resultados reales de diagnóstico.
- Nueva utilidad: 01_IA_Internas/modulos/Taller/tools/diagnostico_dispositivos.py.

### Validación pendiente
- Los cambios están escritos en main, pero no se ha confirmado un workflow CI para estos commits ni se ha probado el arranque real de ambos servicios en Android/Termux o escritorio. No marcar Studio/Taller como completamente terminados.
- El workflow kdf-validate.yml ya incluye los dos scripts nuevos en py_compile, además de los servidores Studio/Taller. Esto permitirá que una ejecución de CI compruebe la sintaxis.

## 8. Registro de estado

| Fecha | Cambio / hallazgo | Estado |
|---|---|---|
| 2026-12-04 | Inventario inicial de repositorios y mapeo de nombres reales: KDF-Tools, Laucher-LuX y Tel-fono-LuX | Revisado |
| 2026-12-04 | Verificado que demo-repository es un ejemplo genérico y Kdf-Cloud es la app Hyper-LuX A&O, no una nube | Revisado |
| 2026-12-04 | Revisado Playbook y corregido fallback de texto de relleno y creación de audiolibros silenciosos | Código actualizado; pruebas de dispositivo pendientes |
| 2026-12-04 | Teléfono-LuX: llamadas y telemetría inspeccionadas como parcialmente simuladas | No aprobado |
| 2026-12-04 | Mensajes-LuX: el envío inspeccionado guarda localmente y el mensaje de voz no adjunta audio real | No aprobado |
| 2026-12-04 | infinity-puente identificado como inventario obsoleto; borrado completo de repositorios no está disponible desde el conector actual | Pendiente de operación |

**Regla de calidad:** registrar cada modificación posterior con rutas exactas, motivo, commit, pruebas ejecutadas y resultado. Diferenciar siempre entre “interfaz creada”, “código integrado”, “compilado”, “probado en dispositivo” y “publicado”.
