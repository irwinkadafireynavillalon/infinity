# Infinity Bootstrap

Instalador y reparador multiplataforma para Android/Termux, Linux, Windows y macOS.

## Android / Termux (primer arranque recomendado)

Desde la raíz del repositorio clonado:

```bash
bash install-termux.sh
```

El script:
- actualiza los índices de paquetes de Termux;
- instala Python, pip, NumPy, Pillow, FFmpeg, Git, OpenSSL y cURL mediante `pkg`;
- instala el núcleo Python de Infinity sin forzar compilaciones nativas de NumPy/Pillow;
- detecta arquitectura, Python, `llama-server`, FFmpeg y modelos GGUF;
- conserva modelos existentes y solo descarga el modelo de chat predeterminado cuando falta y hay espacio suficiente;
- inicia el MCP local en `127.0.0.1:8080` y los servicios principales registrados;
- muestra el estado final y las rutas de registros.

El chat queda en `http://127.0.0.1:4445/`. La inferencia local usa el motor compatible que esté instalado y disponible en el dispositivo.

## Ejecución manual

Desde `01_IA_Internas`:

```bash
python -m modulos.Infinity.installer.bootstrap
```

Reparación del núcleo:

```bash
python -m modulos.Infinity.installer.bootstrap --repair
```

Reintentar backend Python `llama-cpp-python` únicamente con wheel binaria compatible:

```bash
python -m modulos.Infinity.installer.bootstrap --install-backend
```

Impedir descargas de modelos:

```bash
python -m modulos.Infinity.installer.bootstrap --no-model-download
```

## Herramientas MCP locales

El MCP de Termux escucha solo en `127.0.0.1:8080`. Incluye herramientas de estado, listado y lectura acotada de archivos, búsqueda de texto, estado/historial Git y estado de servicios. No ofrece una consola shell arbitraria ni permite leer fuera del repositorio.

## Seguridad y límites

- Nunca elimina modelos, archivos del usuario ni configuraciones existentes.
- No compila llama.cpp automáticamente ni instala aceleradores sin validar soporte.
- No guarda claves privadas, tokens de servicio ni contraseñas dentro del repositorio.
- No expone el puerto MCP a Internet; el acceso remoto requiere el emparejamiento seguro del puente.
- La instalación de dependencias no significa que cada módulo o motor opcional esté disponible; el diagnóstico informa lo detectado.
- No descarga automáticamente modelos de imagen, vídeo, visión o embeddings: cada familia requiere un backend y requisitos de hardware específicos.
