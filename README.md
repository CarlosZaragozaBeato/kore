# Kore Android

Kore es el archivo personal de la vida de un runner: una aplicación Android local-first para conservar zapatillas, sesiones memorables y la evolución completa de marcas personales. Esta rama contiene exclusivamente la aplicación móvil y su documentación; no incluye backend, PostgreSQL ni servicios Python.

## Estado

La versión 1.0 combina un modo demostración con un archivo local funcional:

- Inicio operativo con zapatillas activas y suma rápida de kilómetros.
- Museo de sesiones elegidas por el usuario, detalle FIT con trazado GPS, ritmos, vueltas y galería privada de fotos/vídeos.
- Marcas personales actuales e históricas.
- Zapatillas, cargas rápidas de kilometraje, valoraciones y fases de uso.
- Ajustes, sesión local y conexión personal a Suunto.

La creación del archivo, el ciclo de zapatillas, el flujo hacia el Museo y las marcas personales ya son funcionales.

Suunto puede configurarse localmente desde Ajustes. Las credenciales se cifran fuera de la sesión y Museo/Marcas solo consultan el día elegido. Kore convierte los resúmenes en actividades idempotentes, descarga el FIT de esas actividades y conserva una proyección compacta para el detalle del Museo.

## Compilar

Desde `kore_android/`, con JDK 21 y el SDK Android instalado (API 36):

```bash
./gradlew :session-core:test :app:assembleDebug :app:lintDebug
```

Configura `JAVA_HOME` y `ANDROID_HOME` para tu equipo, o `sdk.dir` en el
`local.properties` local de Android Studio. No versiones ese archivo.

El APK se genera en `kore_android/app/build/outputs/apk/debug/app-debug.apk`.

Para retomar trabajo en otro dispositivo o con otro agente, empieza por
[AGENTS.md](AGENTS.md) y [CONTEXT.md](CONTEXT.md). Después consulta
[kore_android/README.md](kore_android/README.md), [PRODUCT_VISION.md](PRODUCT_VISION.md),
[KORE_SESSION.md](KORE_SESSION.md), [ARCHITECTURE.md](ARCHITECTURE.md) y
[FUTURE_PROPOSALS.md](FUTURE_PROPOSALS.md).
