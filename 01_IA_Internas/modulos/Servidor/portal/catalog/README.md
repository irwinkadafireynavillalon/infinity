# Catálogo de aplicaciones del servidor Infinity

Este catálogo no escanea APK ni proyectos de trabajo. Solo presenta paquetes publicados expresamente como listos.

## Publicar una aplicación

Añade una entrada a apps.json con estos campos:

- id: identificador único en minúsculas.
- name, version, description.
- platforms: android, windows, linux, macos, web, u otro destino claro.
- format: APK, AAB, ZIP, EXE, MSI, DMG, PKG, AppImage, DEB, RPM o TAR.GZ.
- artifact: ruta relativa al workspace donde existe el paquete final.
- status: debe ser ready.
- published: debe ser true.
- sha256: recomendable; si se proporciona, se verifica antes de mostrar y descargar.

Ejemplo:

    {
      "id": "mi-aplicacion",
      "name": "Mi aplicación",
      "version": "1.0.0",
      "description": "Descripción para usuarios.",
      "platforms": ["android"],
      "format": "APK",
      "artifact": "releases/mi-aplicacion-1.0.0.apk",
      "status": "ready",
      "published": true,
      "sha256": "SHA256_REAL_DEL_PAQUETE"
    }

La aplicación solo aparece si el archivo existe dentro del workspace y, cuando hay checksum, coincide. Las aplicaciones en desarrollo, builds temporales y artefactos detectados automáticamente no se muestran en la tienda.

## Atención a clientes

Los tickets del portal se guardan en una base SQLite local fuera del repositorio. Categorías actuales: soporte técnico, ventas, cuenta, facturación, reporte de errores, sugerencias y otros. Esta etapa crea folios y permite consultar estado localmente; no integra todavía correo automático, mensajería, pasarela de pago ni agentes remotos.
