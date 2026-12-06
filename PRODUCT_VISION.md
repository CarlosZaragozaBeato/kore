# Visión de producto de Kore

## Propósito

Kore es el archivo personal de la vida de un runner: una aplicación Android local-first donde conservar zapatillas, entrenamientos memorables y la evolución de todas las marcas personales. No planifica bloques ni prescribe entrenamiento.

La experiencia debe sentirse como un museo personal, no como una tabla de actividad. Cada elemento importante puede tener contexto, relato, relaciones y una presentación cuidada. La sesión portátil del usuario es la fuente de verdad; no existe backend ni base de datos.

## Áreas de la aplicación

- **Inicio:** vistazo operativo a las zapatillas activas y suma rápida de kilómetros; no resume actividades ni otras colecciones.
- **Museo:** sesiones elegidas explícitamente por el usuario, con historia, métricas, etiquetas, zapatillas y marcas vinculadas.
- **Marcas:** PB actuales e histórico completo por distancia, incluyendo cuándo y en qué actividad se lograron.
- **Zapatillas:** rotación activa, kilometraje, coste, valoraciones, usos por etapas e histórico retirado.
- **Ajustes:** sesión portable, fuentes externas, importación/exportación y privacidad.

## Idioma propio e independencia de proveedor

Kore nunca usa entidades Suunto como modelo interno. Define un vocabulario canónico:

- `activity`: actividad deportiva normalizada.
- `sourceRef`: referencia al proveedor y al identificador externo.
- `museumEntry`: pieza seleccionada para el museo, con snapshot y relato personal.
- `personalBest`: marca lograda en una distancia y su evidencia.
- `shoe`: zapatilla y su ciclo de vida.

Suunto es el primer adaptador. Garmin, COROS, Polar, Strava, un FIT o una entrada manual deben poder producir las mismas entidades sin cambiar el archivo de sesión ni la interfaz.

La carga desde proveedores es deliberada y puntual: el usuario elige una fecha y Kore consulta solo ese día. No existe sincronización masiva en segundo plano.

## Zapatillas

Cada zapatilla conserva:

- Marca, modelo, variante y tipo.
- Fecha de alta, precio y moneda.
- Kilómetros iniciales, asignados y corregidos manualmente.
- Límite orientativo y estado: activa, en observación o retirada.
- Valoraciones por comodidad, respuesta, estabilidad, agarre y durabilidad.
- Notas generales y notas históricas fechadas.
- Fases de uso, por ejemplo: `0–200 km: series` y `200–700 km: rodajes`.
- Actividades vinculadas para reconstruir su kilometraje sin duplicar el entrenamiento.

El límite es una ayuda personal, no una afirmación médica o del fabricante.

## Museo de sesiones

Importar actividades no las convierte automáticamente en piezas del museo. El usuario elige un día o actividad y crea una pieza con título, motivo, relato, etiquetas y vínculos a zapatillas/PB.

La pieza guarda un snapshot de las métricas relevantes para que el recuerdo siga siendo visible aunque el proveedor deje de estar conectado. FIT, GPS y muestras masivas pueden mantenerse como adjuntos privados opcionales.

La pantalla principal del Museo solo muestra piezas ya guardadas. La carga de un día, el alta manual y la selección de actividades viven dentro de una única acción `Añadir`. Su detalle reúne métricas, relato, zapatilla, origen y galería privada de fotos/vídeos; ruta, vueltas y gráficos solo aparecen cuando existan datos reales para dibujarlos.

## Marcas personales

Kore conserva todas las marcas, no solo la mejor actual. Cada registro incluye distancia, tiempo, ritmo derivado, fecha, tipo de evidencia, actividad y pieza de museo relacionada. La marca actual se deriva de la mejor válida; las anteriores forman una línea temporal.

Las marcas pueden proceder de carrera oficial, entrenamiento, estimación o entrada manual, y deben mostrar ese origen sin mezclarlas silenciosamente.

Solo distancia, tiempo y fecha son obligatorios. El origen parte de `manual` y puede cambiarse; actividad, pieza del Museo y notas son relaciones opcionales. Elegir una actividad o recuerdo completa automáticamente sus métricas conocidas.

## Privacidad y portabilidad

La aplicación funciona sin cuenta Kore, backend o base de datos. La sesión `*.kore.json` contiene el archivo semántico completo. Credenciales y tokens viven separados en almacenamiento seguro Android y nunca se exportan. Los binarios grandes pueden añadirse en un paquete de exportación opcional.

## Historia y trabajo pendiente

La lista siguiente describe la evolución inicial, no un backlog vigente. Las
ideas nuevas se anotan en [FUTURE_PROPOSALS.md](FUTURE_PROPOSALS.md) y solo se
implementan cuando el propietario las prioriza. La planificación semanal se
retiró por decisión expresa; no debe reintroducirse sin una nueva petición.

1. Contrato de sesión v2 y migración preservadora desde v1.
2. Mockup nuevo: Inicio, Museo, Marcas, Zapatillas y Ajustes.
3. Creación local de sesión y archivo portable.
4. Ciclo local de zapatillas con ficha, fases, valoraciones e histórico.
5. Actividades canónicas y selección manual para el Museo.
6. Marcas personales actuales e históricas con evidencia. *(Implementado)*
7. Adaptador Suunto hacia el modelo canónico. *(Resumen de entrenamientos implementado)*
8. Cargas manuales fechadas de kilometraje y asignación futura verificable desde actividades.
9. Importación/exportación completa y adaptadores adicionales.
