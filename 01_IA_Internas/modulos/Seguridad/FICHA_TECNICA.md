# Ficha técnica — Seguridad

> **Estado documental inicial:** pendiente de auditoría técnica completa. Esta ficha es el registro vivo del módulo; no declara como instalada o verificada ninguna dependencia que no haya sido comprobada en el repositorio o en el entorno de ejecución.

## Identificación
- **Módulo:** Seguridad
- **Ubicación:** `01_IA_Internas/modulos/Seguridad/`
- **Responsabilidad:** por documentar a partir de sus archivos, rutas, interfaces y pruebas reales.
- **Versión:** por determinar.
- **Última revisión:** 2026-12-05.

## Capacidades
- **Implementadas:** inventariar desde el código existente.
- **Verificadas:** registrar únicamente funciones con evidencia de ejecución o pruebas.
- **No confundir:** código presente no equivale a función operativa.

## Dependencias

| Dependencia | Tipo | Versión/restricción | Estado | Evidencia/observaciones |
|---|---|---|---|---|
| Dependencias Python | Runtime | Leer imports y manifiestos del módulo | Pendiente de auditoría | No asumir paquetes por el nombre del módulo. |
| Dependencias del sistema | Sistema operativo | Detectar comandos/binarios invocados | Pendiente de auditoría | Registrar paquetes apt/pkg requeridos y plataforma. |
| Servicios internos de Infinity | Integración | Usar el servidor propio de Infinity; no Llama como servidor independiente | Arquitectura acordada; integración por verificar | Documentar endpoints y contratos reales. |
| Servicios externos | API/credenciales | Solo si el código los requiere | Pendiente de auditoría | Indicar variables de entorno; nunca guardar secretos. |
| Dependencias de desarrollo/pruebas | Desarrollo | Según tests y herramientas del módulo | Pendiente de auditoría | Separar de dependencias de producción. |

### Inventario exacto de dependencias
Completar tras revisar `requirements*.txt`, `pyproject.toml`, `Pipfile`, `package.json`, archivos de configuración, imports, Dockerfiles, scripts y workflows. Para cada dependencia registrar nombre, versión mínima/fijada, propósito, método de instalación, plataforma compatible y evidencia.

## Motores y servicios asociados
- **Servidor:** servidor propio de Infinity cuando corresponda; no introducir Llama como servidor separado.
- **Otros motores/agentes:** documentar únicamente los que estén conectados realmente.
- **Contratos e interfaces:** pendientes de inventario.

## Integraciones
- **Entradas:** por documentar.
- **Salidas:** por documentar.
- **Módulos relacionados:** por confirmar mediante imports, llamadas y configuración.

## Pruebas y estado operativo
- **Pruebas existentes:** por inventariar.
- **Última ejecución:** no registrada en esta ficha.
- **Resultado:** no verificado.
- **Criterio de terminado:** dependencias resueltas, instalación reproducible, funciones probadas e integración validada.

## Pendientes
1. Auditar el código y manifiestos del módulo.
2. Completar la lista exacta de dependencias y versiones.
3. Distinguir requeridas, opcionales, desarrollo y sistema.
4. Instalar o documentar el procedimiento reproducible, sin modificar el entorno hasta validar compatibilidad.
5. Ejecutar pruebas y guardar evidencias.
6. Actualizar esta ficha y el changelog en cada cambio.

## Registro de cambios
| Fecha | Cambio | Evidencia |
|---|---|---|
| 2026-12-05 | Se crea la ficha técnica base y el apartado de dependencias para auditoría. | Documentación; inventario técnico pendiente. |
