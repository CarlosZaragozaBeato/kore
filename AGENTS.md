# Kore Android: instrucciones para agentes

## Objetivo

Construir el archivo personal de un runner como aplicación Android nativa, local-first y sin backend. La sesión Kore conserva zapatillas, museo de sesiones y evolución de marcas. Suunto es solo el primer adaptador externo.

## Reglas

- La implementación activa vive en `kore_android/`.
- Usar Kotlin, Jetpack Compose y Material 3. No introducir Java, WebView, React Native ni base de datos.
- `session-core` es Kotlin puro y contiene contrato JSON, validaciones y mutaciones.
- El dominio usa `activity`, `sourceRef`, `museumEntry`, `personalBest` y `shoe`; no exponer modelos Suunto fuera de su adaptador.
- Kore no incluye planificación de entrenamientos ni prescribe carreras, carga o puntuaciones de forma. Los campos de planificación existentes se conservan en las sesiones como datos heredados.
- Las actividades externas se recuperan por una fecha elegida por el usuario. No introducir sincronización masiva automática.
- `app` contiene UI, almacenamiento Android y adaptadores. No mutar JSON manualmente desde Compose.
- Preservar campos desconocidos, validar antes de sustituir una sesión y rechazar versiones futuras sin guardar.
- No incluir credenciales Suunto en el APK o la sesión. Los secretos futuros deberán almacenarse separados y protegidos en el dispositivo.
- No incluir `.env`, datos personales, FIT, exportaciones ni contenido de `data/`.
- Registrar implementaciones y decisiones en `worklog/`.
- Registrar ideas posteriores a la V1 en `FUTURE_PROPOSALS.md`. Una propuesta no autoriza su implementación hasta que el usuario la priorice explícitamente.

## Retomar en otro equipo

- Leer [CONTEXT.md](CONTEXT.md) para el estado y los límites actuales; comprobar
  siempre `git status --short --branch`, ramas y últimos commits: el documento
  es una instantánea, no sustituye al estado real del repositorio.
- La rama `android` contiene la app vigente; `feat/backend-postgresql` y otras
  ramas históricas son proyectos anteriores, no dependencias de esta app.
- Antes de cambiar el contrato o un flujo, leer [KORE_SESSION.md](KORE_SESSION.md),
  [ARCHITECTURE.md](ARCHITECTURE.md) y el trabajo relacionado en `worklog/`.
- Evitar trabajar simultáneamente sobre los mismos archivos entre agentes; cada
  agente debe comprobar el estado de Git y coordinar su alcance.
- Una exportación JSON no incluye los archivos FIT ni las fotos/vídeos privados.
  No prometer una restauración completa en otro dispositivo.

## Build

- Gradle Wrapper 8.14.3.
- JDK 21 y bytecode Java/Kotlin 17.
- compile/target SDK 36 y min SDK 24.

Validación mínima:

```bash
cd kore_android
JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./gradlew :session-core:test
JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./gradlew :app:assembleDebug
JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./gradlew :app:lintDebug
```

Comprobar también pantalla estrecha, tema claro/oscuro y un dispositivo real cuando esté disponible.
