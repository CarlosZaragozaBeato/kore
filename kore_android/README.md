# Kore Android

Aplicación Android nativa, local-first y sin backend obligatorio. Sigue la separación validada en Muskop:

- `session-core`: Kotlin puro, contrato JSON, validación y persistencia atómica.
- `app`: Jetpack Compose, almacenamiento privado Android e importación/exportación nativa.

La sesión activa se guarda como `active-session.kore.json` bajo el almacenamiento privado de la aplicación. Importar valida el documento completo antes de sustituirla. Campos desconocidos se conservan y versiones futuras se rechazan sin guardarse.

## Compilar

```bash
JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./gradlew :session-core:test
JAVA_HOME=/usr/lib/jvm/java-21-openjdk ./gradlew :app:assembleDebug
```

El APK debug queda en `app/build/outputs/apk/debug/app-debug.apk`.

## Alcance actual

- Navegación con Inicio, Museo, Marcas y Zapatillas; Ajustes se abre desde Inicio.
- Archivo visual de sesiones especiales, PB actuales/históricos y rotación y vida útil del calzado; Suunto es la primera fuente externa real.
- El modo demostración está claramente marcado y no modifica datos; el archivo real se mantiene separado.
- El núcleo mantiene creación, migración, reapertura, importación y exportación de una sesión Kore v2; el mock expone importación/exportación desde Ajustes.
- Persistencia local atómica y sin base de datos.
- Onboarding y creación/reapertura de sesión funcionales.
- Ciclo de vida funcional de zapatillas: alta, edición, cargas rápidas de kilómetros con histórico, límite, precio, fases de uso, cinco valoraciones y retirada.
- Cargas de kilómetros con entrada decimal exacta e historial para eliminar una carga equivocada con confirmación.
- Museo centrado en piezas guardadas, con cabecera visual de la actividad, métricas técnicas agrupadas, trazado GPS, gráfica de ritmos, laps y galería privada de imágenes/vídeos mediante el selector nativo de Android.
- Marcas personales actuales e históricas con jerarquía centrada en distancia, tiempo y ritmo, tipo de evidencia y vínculos a actividad/Museo.
- Edición y eliminación confirmada de recuerdos, marcas y zapatillas, manteniendo relaciones consistentes.
- Configuración Suunto cifrada con Android Keystore, renovación segura del token y consulta paginada de un único día elegido desde Museo o Marcas. El FIT del día se conserva en almacenamiento privado y se proyecta de forma compacta a la sesión.
- Reproducción automática del trazado GPS por kilómetros, mostrando ritmo, ascenso, descenso, desnivel neto y FC media.
- Gráficas de ritmo y frecuencia cardiaca con reproducción automática e inspección táctil; el color representa la intensidad.
- Autolaps y laps manuales separados visualmente, conservando las métricas disponibles de cada vuelta.
- Gestión desde Ajustes para eliminar en bloque actividades importadas no vinculadas y sus FIT, sin tocar capturas manuales, Museo ni Marcas.

El trazado actual muestra la geometría GPS sin cartografía de calles; no hay sincronización histórica masiva ni asignación automática de kilómetros a zapatillas. Las credenciales nunca se añaden al archivo de sesión ni a recursos compilados del APK.

La interfaz usa la paleta KORE azul/coral/cian en temas claro y oscuro. El icono fuente permanece en `icono_app.webp`; el recurso Android se genera a 432 × 432 conservando su margen transparente para que el launcher no recorte el símbolo.

La conexión directa es para una instalación personal con credenciales propias ya autorizadas. No debe distribuirse un `client_secret` compartido dentro de una aplicación pública.
