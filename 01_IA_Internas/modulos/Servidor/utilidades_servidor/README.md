# Enpresa-O - Centro de Herramientas, Programas y Configuraciones

Este directorio (`Enpresa-O`) contiene el repositorio organizado de herramientas, utilidades del sistema, configuraciones y funciones de soporte para el funcionamiento autónomo del **Servidor Eterno** en Termux/Android.

## Estructura de Directorios

```text
Enpresa-O/
├── 01_IA_Internas/
│   └── Modelos_GGUF/         # Modelos locales GGUF (ej. paraphrase-multilingual-minilm-l12-v2-q8_0.gguf)
├── 02_Utilidades_Sistema/    # Scripts de monitoreo, diagnóstico y mantenimiento
│   ├── monitor_recursos.py   # Monitoreo de CPU, Memoria, Batería y Procesos
│   └── network_diagnostic.sh # Diagnóstico de red, puertos y VPN
├── 03_Configuraciones/       # Archivos de configuración y perfiles JSON
│   └── server_profiles.json  # Perfiles de nodos, clúster y respaldos
└── 04_Herramientas_IA/       # Utilidades y plantillas para agentes y modelos de lenguaje
    └── prompt_templates.json # Prompts de sistema y flujos de evolución
```

## Descripción de Componentes

- **Utilidades del Sistema**: Permiten auditar el estado del dispositivo Android (batería, memoria Termux, conectividad) para asegurar la alta disponibilidad del servidor.
- **Configuraciones**: Parametrización centralizada para despliegues flexibles.
- **Herramientas de IA**: Prompts estructurados y esquemas para la interacción con los motores de inferencia local (Gemma, embeddings, etc.).
