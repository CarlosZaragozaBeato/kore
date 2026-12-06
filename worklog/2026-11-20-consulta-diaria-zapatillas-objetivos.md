# Consulta diaria, zapatillas y objetivos

Fecha: 2026-11-20
Rama: `feat/android-mobile`

## Decisiones

- Se elimina Rutas de la interfaz, navegación y contrato de nuevas sesiones. El campo de archivos antiguos se conserva como desconocido para evitar pérdida de datos.
- Suunto deja de ofrecer sincronizaciones de 30 días o diez años. Museo y Marcas consultan exclusivamente la fecha seleccionada por el usuario.
- El kilometraje cotidiano se añade sin teclado: presets de 5, 10, 15 y 20 km, deslizador discreto de 0,5 a 50 km y confirmación explícita.
- Cada carga de una zapatilla queda fechada en `distanceEntries`; `currentKm` continúa como total de lectura rápida.
- Inicio muestra hasta tres zapatillas activas con total, límite y progreso.
- Se crea Objetivos/Carreras como calendario e histórico, sin planificación ni prescripción de entrenamiento.

## Implementación

- Nuevo dominio `goal`, operaciones de alta y cierre, pantalla Carreras y pruebas del contrato.
- Nuevo flujo `synchronizeSuuntoDate`, selector Material 3 reutilizable y mensajes específicos por fecha.
- Nuevo flujo `addShoeKilometers` con validación, trazabilidad y resumen visual.
- Documentación y reglas del repositorio alineadas con el nuevo alcance.

## Verificación

- `:session-core:test`: 12 pruebas superadas.
- `:app:assembleDebug`: APK generado correctamente.
- `:app:lintDebug`: 0 errores, 6 avisos de versiones y 6 sugerencias no bloqueantes.
