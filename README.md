# Etter

**Etter** es una alternativa de código abierto al agente personal de IA **Meta Muse**, construida con **Kotlin Multiplatform (KMP)** y **Compose Multiplatform**.

La base reutiliza los componentes de [Overcast](https://github.com/sameerasw/Overcast) de Sameer: el tema Material 3, las burbujas de conversación, las preguntas de ejemplo y la arquitectura de proveedores de IA. La aplicación está organizada para Android, Desktop (JVM) e iOS.

## Funcionalidad incluida

- Chat con historial persistente y preguntas de ejemplo.
- Proveedores Gemini, OpenAI, OpenRouter y Mistral AI, además de APIs compatibles con OpenAI.
- Instrucciones personalizables del agente y nombre configurable.
- Memoria local editable que se comparte como contexto con el modelo.
- Herramienta de clima reutilizando el proveedor Open-Meteo de Overcast.
- Las acciones de herramientas requieren aprobación explícita antes de ejecutarse.
- Las claves de API se mantienen solo en memoria; no se escriben en el almacenamiento del dispositivo.

## Alcance actual

Esta versión implementa el chat, la memoria local, las instrucciones y la aprobación de una herramienta de clima. Todavía no incluye la VM aislada, el navegador automatizado ni los conectores externos de Meta Muse; esas capacidades requerirían una capa de tools y permisos adicional.

## Estructura

```
etteragent/
├── shared/          # Lógica KMP compartida
│   ├── ai/          # Proveedores, clientes HTTP y modelos de conversación
│   ├── agent/       # Repositorio, memoria, herramientas y aprobación
│   └── weather/     # Modelos y proveedor Open-Meteo reutilizados
├── composeApp/      # UI multiplataforma
│   ├── ui/theme/    # Tema basado en Overcast
│   ├── ui/components/# Burbujas y tarjetas de acciones
│   └── ui/screens/  # Chat y ajustes del agente
└── gradle/          # Catálogo de versiones
```

## Plataformas

| Plataforma | Entry point |
| --- | --- |
| Android | `MainActivity` |
| Desktop | `main` con Compose Desktop |
| iOS | `IOSApp` mediante el framework KMP |

## Building

Requiere JDK 17+, Android SDK y las dependencias de Compose Multiplatform.

```bash
# Android
./gradlew :composeApp:assembleDebug

# Desktop
./gradlew :composeApp:run
```

## CI

Los workflows de `.github/workflows/` compilan la APK de Android y generan una distribución portable para Linux, Windows y macOS. Se ejecutan en pushes a `main`, pull requests y dispatch manual; cada trabajo sube su artefacto durante 7 días.

## Créditos y licencia

- Basado en [Overcast](https://github.com/sameerasw/Overcast) por Sameer (sameerasw), licencia MIT.
- Datos de clima de [Open-Meteo](https://open-meteo.com).
- [MIT](LICENSE)
