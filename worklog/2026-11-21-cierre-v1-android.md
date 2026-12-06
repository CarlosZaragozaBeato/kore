# Cierre de Kore Android V1

## Decisión

La versión actual de Kore Android se acepta como V1. A partir de este punto no se amplía funcionalidad por defecto: las ideas nuevas se registran primero en `FUTURE_PROPOSALS.md` y se implementan únicamente después de priorizarlas expresamente.

## Alcance consolidado

- Archivo local y portable sin backend ni base de datos.
- Inicio centrado en zapatillas activas y carga rápida de kilómetros.
- Museo de actividades con recuerdos, multimedia, métricas FIT, laps y reproducciones visuales.
- Marcas personales actuales e históricas con evidencia.
- Gestión completa de zapatillas y su kilometraje.
- Integración personal con Suunto mediante consulta explícita de una fecha.
- Administración segura de actividades importadas no vinculadas.
- Temas claro y oscuro, paleta e icono KORE.

## Verificación de cierre

- 14 pruebas de `session-core` correctas.
- APK debug ensamblado correctamente.
- Lint Android sin errores.
- `.env`, `data/`, FIT y credenciales permanecen fuera de Git.

## Organización Git

La V1 Android vive en su línea de desarrollo Android. El backend histórico y PostgreSQL permanecen en una línea separada y no deben combinarse con esta aplicación local-first.
