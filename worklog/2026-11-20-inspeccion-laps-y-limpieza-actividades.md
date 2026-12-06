# Inspección de actividad, laps y limpieza

## Museo

- La ruta responde a pulsación y arrastre mostrando distancia, altitud y coordenadas del punto más próximo.
- La gráfica de ritmo responde a pulsación y arrastre mostrando distancia y ritmo, con guía y punto de selección.
- Los puntos de ruta nuevos conservan también su distancia acumulada en la proyección compacta.
- Las vueltas se separan en `Autolaps` y `Laps manuales`.
- Cada vuelta prioriza distancia, tiempo, ritmo, FC media y ascenso; FC máxima, cadencia, potencia y descenso quedan como segundo nivel.
- Se corrigió la interpretación del enum FIT `lap_trigger`, incluyendo `manual`, final de sesión y equipamiento.

## Zapatillas

- Las tres tarjetas resumen superiores tienen una altura fija común y reservan dos líneas para su etiqueta.

## Administración de actividades

- Ajustes muestra el total local y cuántas actividades importadas sin vincular pueden limpiarse.
- La acción masiva exige confirmación.
- Se conservan actividades manuales y todas las vinculadas a Museo o Marcas.
- Después de guardar la sesión depurada se eliminan los FIT privados correspondientes.

## Verificación

- Se añadió una prueba que demuestra que la limpieza elimina una importación suelta y conserva evidencia y capturas manuales.
- Pruebas, ensamblado del APK y lint se ejecutan al cerrar el cambio.
- La interacción táctil debe validarse finalmente en un dispositivo real.
