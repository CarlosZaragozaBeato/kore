# Sesión personal de Kore v2

La sesión Kore es el archivo canónico y portátil del corredor. La versión actual se identifica con `"koreSession": 2` y funciona sin backend ni base de datos.

## Secciones

| Sección | Responsabilidad |
|---|---|
| `profile` | Identidad local y fechas del archivo. |
| `activities` | Actividades normalizadas necesarias para histórico, relaciones y consulta offline. |
| `museum` | Sesiones especiales elegidas por el usuario y su relato personal. |
| `personalBests` | Todas las marcas actuales e históricas con evidencia. |
| `shoes` | Fichas, valoraciones, cargas de kilómetros, uso por fases y ciclo de vida del calzado. |
| `sources` | Conexiones y cursores por proveedor; nunca secretos. |
| `settings` | Preferencias portátiles. |

## Actividad canónica

Una `activity` utiliza campos Kore estables: `id`, `sport`, `startedAt`, `durationSeconds`, `distanceMeters`, métricas normalizadas, laps relevantes y relaciones. Su procedencia vive exclusivamente en:

```json
{
  "sourceRef": {
    "provider": "suunto",
    "externalId": "...",
    "importedAt": "..."
  }
}
```

El adaptador convierte cada proveedor a este idioma. Ninguna pantalla depende de nombres de campos Suunto.

Las actividades de proveedor son idempotentes por `sourceRef.provider + sourceRef.externalId`. Una sincronización posterior actualiza sus campos conocidos, conserva campos futuros y no duplica el entrenamiento. Las credenciales y tokens nunca forman parte de `activities`, `sources` ni del archivo exportado.

La primera implementación permite registrar manualmente `title`, `sport`, fecha, duración, distancia, desnivel y frecuencia cardiaca media. Al no solicitar hora, conserva esa captura como fecha de calendario y usa mediodía UTC como `startedAt` técnico; un proveedor real aportará el instante exacto.

El adaptador Suunto resume `workoutKey`, actividad, tiempos, distancia, ascenso y frecuencia cardiaca media. Conserva el instante UTC exacto y calcula la fecha local con `timeOffsetInMinutes`. Cada consulta usa los límites del único día elegido por el usuario; no recorre automáticamente el histórico.

Para las actividades de ese día descarga también el FIT y añade `details`: trazado GPS simplificado, muestras simplificadas de ritmo y frecuencia cardiaca, resúmenes por kilómetro, laps y agregados como FC máxima, descenso, cadencia, potencia, calorías, altitud y temperatura cuando el dispositivo los proporciona. `fitPath` referencia el binario privado para permitir reprocesarlo. Volver a consultar el día reemplaza esa proyección de forma idempotente.

Las actividades importadas que no estén vinculadas a una pieza del Museo ni a una marca pueden eliminarse en bloque desde Ajustes. La limpieza conserva las actividades manuales y cualquier evidencia relacionada, y retira también los adjuntos FIT de las actividades borradas.

## Pieza de museo

Una `museumEntry` contiene:

- Identificador propio y `activityId` cuando existe actividad importada.
- Snapshot de fecha, distancia, duración, ritmo y métricas esenciales.
- Título, relato, motivo, etiquetas y fecha de incorporación.
- `shoeIds` y `personalBestIds` relacionados.
- Referencias opcionales a adjuntos privados.

`media` conserva únicamente identificador, tipo, nombre visible, fecha y ruta relativa de cada foto o vídeo. Los binarios se copian a `files/media/museum/` dentro del almacenamiento privado de Android y no inflan el JSON. Exportar solo la sesión no incluye esos archivos; una futura exportación completa deberá empaquetarlos junto al documento.

El snapshot evita que el recuerdo desaparezca si se desconecta o elimina la fuente externa.

Kore impide crear dos piezas para la misma actividad. Registrar una actividad no la incorpora automáticamente: siempre exige una elección y un relato explícitos.

## Marca personal

Cada `personalBest` conserva `distanceMeters`, `durationMillis`, `achievedAt`, `evidenceType`, `activityId`, `museumEntryId` y notas. No se sobrescribe una marca anterior: la actual se calcula como el mejor registro válido de la distancia y el resto permanece en la cronología.

Los tipos de evidencia admitidos son `official_race`, `training`, `estimate` y `manual`. Si se vinculan actividad y pieza del Museo, ambas deben representar la misma sesión. La pieza conserva también el identificador de la marca para mantener la relación en ambos sentidos.

## Zapatilla

Cada `shoe` conserva identidad, `acquiredAt`, precio/moneda, tipo, límite, estado, notas y valoraciones de comodidad, respuesta, estabilidad, agarre y durabilidad. `distanceEntries` registra cada suma manual con identificador, kilómetros y fecha, mientras `currentKm` mantiene el total visible.

`usagePhases` es opcional y describe la intención por intervalo de kilómetros cuando el usuario quiere planificar cambios de uso:

```json
[
  {"fromKm": 0, "toKm": 200, "purpose": "Series y competición"},
  {"fromKm": 200, "purpose": "Rodajes rápidos"}
]
```

Retirar una zapatilla cambia su estado y fecha de retirada, pero conserva toda la ficha en el histórico.

Las notas también son opcionales. Una ficha mínima solo necesita identidad, tipo, fecha de alta, kilometraje, límite, precio y valoraciones.

Los campos `routes`, `goals`, `weekExercises`, `acceptedWeeks` y
`exerciseTemplates` de sesiones anteriores no forman parte del contrato activo.
Si aparecen al importar, se conservan como campos desconocidos para garantizar
una exportación no destructiva; la interfaz actual no permite editarlos.

## Límites y seguridad

La sesión no incluye credenciales, tokens, respuestas originales ni muestras de alta frecuencia completas. Estos elementos viven en almacenamiento seguro o como adjuntos privados. Para poder consultar el Museo offline sí conserva una proyección limitada del trazado y el ritmo; el FIT íntegro permanece fuera del JSON. Importar valida antes de sustituir la sesión; los campos desconocidos se conservan y las versiones futuras se rechazan.

El núcleo Kotlin migra v1 a v2 añadiendo el nuevo archivo runner y preservando íntegramente los campos anteriores como datos desconocidos recuperables.
