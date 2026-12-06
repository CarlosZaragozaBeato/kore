# Contexto para retomar Kore

## Punto de partida

Kore es una app Android personal, local-first y sin backend ni base de datos.
Su finalidad es conservar la historia de un corredor: zapatillas, sesiones
especiales en un museo y marcas personales. Suunto es el primer proveedor, no el
modelo de dominio. El propietario busca una experiencia simple y visual.

Esta guía es una instantánea del 5 de diciembre de 2026. Al crearla, la rama
`android` estaba limpia en `7cb70ba` y su referencia local `origin/android`
apuntaba al mismo commit. Comprueba el estado actual y el remoto antes de actuar;
no se ha hecho un fetch para esta instantánea.

## Lee primero

1. [AGENTS.md](AGENTS.md): reglas de desarrollo y validación.
2. [PRODUCT_VISION.md](PRODUCT_VISION.md): propósito y alcance de producto.
3. [ARCHITECTURE.md](ARCHITECTURE.md) y [KORE_SESSION.md](KORE_SESSION.md):
   almacenamiento, formato y privacidad.
4. [kore_android/README.md](kore_android/README.md): capacidades y compilación.
5. [worklog/](worklog/): historial; las decisiones recientes prevalecen sobre
   propuestas o apuntes antiguos. [FUTURE_PROPOSALS.md](FUTURE_PROPOSALS.md)
   recoge ideas, no una autorización automática para desarrollarlas.

## Producto vigente

- Inicio muestra zapatillas activas y acceso rápido para sumar kilómetros.
- Zapatillas conserva ficha, kilometraje, límite, valoraciones, fases e histórico.
  La entrada permite dos decimales y una carga incorrecta puede eliminarse con
  confirmación desde su historial.
- Museo guarda actividades elegidas con relato, medios privados y, cuando hay
  datos, ruta, ritmos, frecuencia cardiaca y vueltas.
- Marcas muestra registros actuales e históricos y su evidencia.
- Ajustes gestiona sesión, conexión Suunto y actividades importadas sin vínculos.
- Suunto consulta exclusivamente la fecha elegida; no hay carga masiva automática.

La planificación de entrenamientos, bloques semanales, carreras y objetivos se
retiró por decisión del propietario. No reintroducirla ni prescribir cargas sin
una nueva petición. La retirada no debe borrar campos heredados de una sesión.

## Mapa técnico

`kore_android/app/` contiene Compose, navegación, repositorio Android y el cliente
Suunto. `kore_android/session-core/` contiene el contrato JSON v2, mutaciones,
normalización, parser FIT y pruebas Kotlin. `worklog/` registra cambios.
La rama histórica `feat/backend-postgresql` no forma parte del runtime Android;
no fusionar código o infraestructura antiguos por asumir que faltan.

## Datos y traslado a otro dispositivo

El JSON de sesión se importa y exporta explícitamente y conserva campos
desconocidos. La importación sustituye la sesión activa: exportar primero una
copia si se necesita conservarla. Los FIT y las fotos/vídeos del Museo son
archivos privados separados y **no se incluyen en la exportación JSON actual**;
una sesión importada puede mantener referencias a adjuntos no disponibles.
No se ha implementado una restauración completa de adjuntos.

Las credenciales Suunto se guardan cifradas en Android, fuera de la sesión y del
APK. No versionar ni compartir `.env`, tokens, datos exportados, FIT o fotos.
Una instalación nueva necesita su propia configuración autorizada; no introducir
un secreto compartido en una distribución pública.

## Validación y punto de continuación

El último trabajo documentado retiró Bloques, conservó los datos de planificación
heredados y mejoró la precisión del kilometraje en Inicio. En esa ejecución las
pruebas del núcleo y `assembleDebug` pasaron; `lintDebug` se interrumpió tras
varios minutos sin salida, por lo que queda **pendiente de repetir**, no aprobado.
No hay confirmación de pruebas en dispositivo para esa versión.

En un equipo nuevo instala JDK 21 y Android SDK 36, configura sus rutas locales y
ejecuta desde `kore_android/`:

```bash
./gradlew :session-core:test :app:assembleDebug :app:lintDebug
```

El APK debug queda en `kore_android/app/build/outputs/apk/debug/app-debug.apk`.
Para comprobar la experiencia: alta y corrección de kilómetros con decimales,
importación/exportación preservadora, consulta Suunto por día, visualización del
Museo y pruebas en claro/oscuro, pantalla estrecha y dispositivo real.

La intención actual es optimizar y simplificar la aplicación existente. Antes de
ampliar funcionalidades, inspeccionar los flujos reales, identificar problemas
con evidencia y acordar prioridades con el propietario; conservar sus datos y
cualquier cambio sin confirmar encontrado en el árbol de trabajo.
