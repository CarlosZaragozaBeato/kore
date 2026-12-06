# Reproducción de ruta, ritmo y frecuencia cardiaca

## Datos

- La proyección FIT incorpora hasta 160 muestras de frecuencia cardiaca por distancia.
- Los puntos GPS conservan distancia acumulada.
- Se calculan resúmenes por kilómetro con ritmo, ascenso, descenso, desnivel neto y FC media.
- Los nuevos campos se serializan en la sesión y mantienen compatibilidad con actividades anteriores.

## Museo

- La ruta deja de responder al tacto y se reproduce automáticamente kilómetro a kilómetro.
- El tramo recorrido se destaca sobre el trazado pendiente y un marcador avanza por la ruta.
- La ficha del kilómetro activo presenta ritmo, ascenso, descenso, desnivel con signo y FC media.
- La evolución de ritmo mantiene inspección táctil y añade reproducción automática.
- Cada segmento del ritmo usa una interpolación cian-coral: los ritmos más intensos se acercan al coral.
- Se añade evolución de frecuencia cardiaca con reproducción, inspección táctil y color según intensidad.
- Los laps muestran desnivel neto con signo; un lap descendente presenta, por ejemplo, `−18 m`, además del ascenso y descenso separados.

## Compatibilidad

- Las actividades ya guardadas necesitan volver a cargarse por fecha para obtener kilómetros y muestras de FC.
- Si una actividad no incluye GPS o frecuencia cardiaca, Kore omite únicamente la visualización no disponible.

## Verificación

- El parser sintético comprueba muestras de FC y cálculo de ascenso por kilómetro.
- Pruebas, APK y lint se ejecutan al cerrar el cambio.
- La velocidad y ergonomía de los controles requieren validación final en dispositivo real.
