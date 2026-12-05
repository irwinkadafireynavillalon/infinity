# Infinity · módulos y puesta en marcha

Infinity reúne el chat principal y las interfaces de Studio, Taller, Seguridad, Sistema, Archivos y MCP/Skills/Tools. El registro [`modulos/Infinity/registry.json`](modulos/Infinity/registry.json) define cómo localizar y arrancar los servicios. Se conservan puertos alternativos cuando ya funcionan; `termux-mcp` es una dependencia existente y Infinity no levanta un servidor MCP duplicado.

## Android / Termux

Desde la raíz del repositorio:

```bash
bash install-termux.sh
```

El instalador prepara dependencias, integra el comando en `~/.bashrc` y comprueba MCP como servicio opcional. Abre una terminal nueva (o carga el archivo de funciones) y escribe:

```bash
infinity
```

Ese comando inicia el núcleo y abre el chat. Los módulos adicionales se abren bajo demanda desde la interfaz. Para detener los procesos administrados por Infinity, escribe `off`.

Para preparar una identidad SSH local de GitHub, si se necesita:

```bash
bash setup-github-ssh.sh
```

La clave privada permanece en el dispositivo; solo se registra la clave pública en GitHub.

## Módulos

- **Infinity / Chat:** conversación, historial, archivos y medios, voz, investigación web, memoria y orquestación.
- **Studio:** proyectos y herramientas para crear aplicaciones.
- **Taller:** diagnóstico y herramientas de reparación compatibles con los permisos disponibles.
- **Seguridad:** observabilidad y controles que el sistema operativo permita aplicar.
- **Sistema:** automatizaciones y administración local.
- **Archivos:** exploración e intercambio dentro de raíces autorizadas.
- **MCP / Skills / Tools:** catálogo Infinity y cliente del `termux-mcp` instalado.

El avance y las funciones pendientes están en [`ESTADO.md`](ESTADO.md) y [`modulos/Infinity/ROADMAP.md`](modulos/Infinity/ROADMAP.md). La presencia de una pantalla o ruta de API no significa que una función esté verificada en el teléfono. Las funciones que dependen de permisos Android deben probarse allí.
