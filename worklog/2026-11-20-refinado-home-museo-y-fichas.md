# Refinado de Inicio, Museo y fichas

Fecha: 2026-11-20
Rama: `feat/android-mobile`

## Cambios

- Inicio deja de mostrar contadores de actividades, Museo y marcas. Solo enseña zapatillas activas y permite sumar kilómetros sin salir de la pantalla.
- Museo muestra únicamente recuerdos guardados. La acción `Añadir` agrupa consulta de un día en Suunto, alta manual y selección de actividades ya cargadas.
- Cada pieza abre un detalle con distancia, duración, ritmo, pulso, desnivel, origen, zapatilla, relato y etiquetas.
- Se añade galería funcional: selección múltiple nativa de imágenes/vídeos, copia al almacenamiento privado y visualización con componentes Android.
- Las secciones de ruta, vueltas y series temporales no inventan información: explican que requieren importar el detalle real de Suunto.
- Marcas mueve la carga por fecha y el alta manual a un único menú.
- Zapatillas usa calendario, 0 km inicial, límites rápidos y protege el kilometraje histórico durante la edición.
- El apartado Carreras se retiró posteriormente por decisión de producto; los posibles campos antiguos se preservan sin mostrarse.

## Persistencia

- La sesión solo guarda metadatos y rutas relativas de multimedia.
- Los binarios viven en `files/media/museum/`; todavía no forman parte de la exportación JSON simple.

## Verificación

- `:session-core:test`: 12 pruebas superadas.
- `:app:assembleDebug`: APK generado correctamente.
- `:app:lintDebug`: 0 errores, 6 avisos de versiones y 6 sugerencias no bloqueantes.
