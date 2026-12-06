# Detalle FIT en el Museo

## Objetivo

Separar visualmente las métricas del detalle de una pieza y aprovechar los datos completos de la actividad recuperada bajo demanda desde Suunto: ruta, ritmos, vueltas y agregados del dispositivo.

## Implementación

- La consulta de un día descarga el resumen Workout API y el FIT de cada actividad encontrada.
- El FIT original se guarda en almacenamiento privado, separado de credenciales y del JSON exportable.
- `session-core` interpreta mensajes FIT de sesión, lap y record sin acoplar el dominio a Suunto.
- La sesión conserva una proyección compacta: hasta 350 puntos GPS, 160 muestras de ritmo, laps y métricas agregadas.
- El detalle del Museo muestra cuatro métricas principales con separación, datos ampliados, trazado GPS, gráfica de ritmo y vueltas.
- La descarga o lectura fallida de un FIT no impide importar los demás resúmenes del día; la interfaz informa cuántos quedaron sin detalle.

## Decisiones y límites

- Se mantiene la consulta explícita de un solo día; no se introduce sincronización automática o masiva.
- El trazado se dibuja con Compose y no añade SDK, API key ni cartografía externa. Es una vista geográfica de la ruta, todavía no un mapa con calles.
- Los binarios FIT y la multimedia aún no forman parte de la exportación simple del archivo de sesión.
- La compatibilidad debe validarse además con FIT reales de distintos deportes y modelos Suunto.

## Verificación

- Prueba sintética del parser para ruta, ritmo, lap y métricas de sesión.
- Prueba de ida y vuelta de `details` en el contrato JSON.
- Build y lint Android ejecutados al cerrar el cambio.
