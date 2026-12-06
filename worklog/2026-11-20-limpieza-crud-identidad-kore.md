# Limpieza, CRUD e identidad KORE

Fecha: 2026-11-20
Rama: `feat/android-mobile`

## Producto

- Se elimina Carreras de navegación, código y contrato de nuevas sesiones. `goals` antiguo se preserva como campo desconocido.
- La navegación queda en Inicio, Museo, Marcas y Zapatillas; Ajustes continúa accesible desde Inicio.
- Museo y Marcas reducen ruido visual y concentran las altas/importaciones en una acción principal.

## Gestión de datos

- Museo permite editar y eliminar recuerdos. Eliminar conserva la actividad, desvincula marcas y retira su multimedia privada.
- Marcas permite editar o eliminar tanto la marca vigente como entradas históricas.
- Zapatillas conserva edición y retirada, y añade eliminación definitiva confirmada.
- Las operaciones limpian relaciones cruzadas para no dejar referencias rotas.
- En Marcas solo distancia, tiempo y fecha son obligatorios. Elegir una actividad o pieza del Museo precarga esos valores.

## Identidad visual

- Se aplica la paleta azul/coral/cian suministrada a los temas claro y oscuro.
- Se actualizan splash, barras del sistema, estados y datos de demostración.
- `icono_app.webp` se mantiene como fuente y se genera un recurso launcher recortado en `drawable-nodpi/ic_launcher.webp`.

## Verificación

- `:session-core:test`: 11 pruebas superadas, incluyendo edición/eliminación y limpieza de relaciones.
- `:app:assembleDebug`: APK generado correctamente.
- `:app:lintDebug`: 0 errores, 6 avisos de versiones y 6 sugerencias no bloqueantes.
