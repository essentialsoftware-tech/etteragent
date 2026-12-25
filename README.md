# Etter ☁️

**Etter** es una alternativa de código abierto_based_ en [Overcast](https://github.com/sameerasw/Overcast) de Sameer, convertida por completo a **Kotlin Multiplatform (KMP)**.

Mantiene la lógica y la UI de Overcast mientras lo hace multiplataforma: **Android**, **Desktop** (Windows/macOS/Linux) e **iOS**.

## ¿Qué es Etter?

Etter es una app de clima inmersiva construida con Material 3. Lee del proveedor que elijas en ajustes — Open-Meteo es el predeterminado y no requiere API key.

## Plataformas soportadas

| Plataforma | Estado |
|-----------|--------|
| Android   | ✅ Compose Multiplatform |
| Desktop (JVM) | ✅ Compose Multiplatform |
| iOS       | ✅ Compose Multiplatform (framework KMP) |

## Estructura del proyecto

```
etteragent/
├── shared/          # Código compartido KMP
│   ├── weather/     # Modelos de datos del clima
│   │   ├── model/   # WeatherSnapshot, HourlyForecast, etc.
│   │   └── provider/# OpenMeteoProvider, WeatherProvider interface
│   └── WeatherRepository.kt
├── composeApp/      # UI en Compose Multiplatform
│   ├── ui/theme/    # Tema Material 3
│   ├── ui/screens/  # Pantallas (weather, etc.)
│   └── MainActivity / main (desktop)
├── build.gradle.kts
├── settings.gradle.kts
└── gradle/libs.versions.toml
```

## Proveedores de clima

- **Open-Meteo** (predeterminado, sin API key) — ✅ Convertido a KMP
- Otros proveedores de Overcast (MET Norway, NWS, etc.) — pendientes de conversión

## Building

Requiere JDK 17+ y Android SDK.

```bash
# Android
./gradlew :composeApp:assembleDebug

# Desktop
./gradlew :composeApp:run
```

## Credits

- Basado en [Overcast](https://github.com/sameerasw/Overcast) por Sameer (sameerasw) — MIT License
- [Open-Meteo](https://open-meteo.com) para datos de pronóstico y geocodificación

## License

[MIT](LICENSE)
