#!/usr/bin/env bash
# create_kdf_app.sh
# Generador de proyectos Android básico para KDFStudio
# Uso: ./create_kdf_app.sh NombreDelApp com.ejemplo.paquete

set -e

if [[ $# -ne 2 ]]; then
  echo "Uso: $0 <NombreDelApp> <Paquete>"
  exit 1
fi

APP_NAME=$1
PACKAGE_NAME=$2

# Directorio del proyecto KDFStudio
BASE_DIR="$HOME/KDF/KDFStudio"

# Crear nueva carpeta para la app generada
NEW_APP_DIR="$BASE_DIR/${APP_NAME}App"
mkdir -p "$NEW_APP_DIR"

# Copiar plantilla mínima (usaremos el módulo 'app' existente como base)
cp -r "$BASE_DIR/app" "$NEW_APP_DIR/"

# Renombrar paquete en los archivos Kotlin/Java y Manifest
find "$NEW_APP_DIR" -type f \( -name "*.kt" -o -name "*.java" -o -name "AndroidManifest.xml" \) -exec sed -i "s/com.kdf.studio/${PACKAGE_NAME}/g" {} +

# Actualizar nombre de la aplicación en strings.xml
sed -i "s/KDFStudio/${APP_NAME}/g" "$NEW_APP_DIR/app/src/main/res/values/strings.xml"

# Actualizar nombre del módulo en settings.gradle.kts (si existe)
if [[ -f "$BASE_DIR/settings.gradle.kts" ]]; then
  echo "include(\":${APP_NAME}App\")" >> "$BASE_DIR/settings.gradle.kts"
fi

# Generar archivo README
cat > "$NEW_APP_DIR/README.md" <<EOF
# ${APP_NAME}App

Proyecto Android generado por **KDFStudio CLI**.

- Paquete: ${PACKAGE_NAME}
- Abrir en Android Studio: \`./gradlew :${APP_NAME}App:assembleDebug\`
EOF

# Hacer ejecutable el script
chmod +x "$NEW_APP_DIR/gradlew"

echo "Proyecto '${APP_NAME}App' creado en $NEW_APP_DIR"
