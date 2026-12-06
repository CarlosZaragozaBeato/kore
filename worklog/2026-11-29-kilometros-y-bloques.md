# Kilómetros y bloques semanales

Se inicia la mejora de kilómetros: el selector ya no presupone 10 km y permite
indicar una distancia exacta de 0,01 a 200 km con hasta dos decimales, además de
mantener accesos rápidos. Antes de confirmar se muestra el cálculo del total.

La ficha de zapatilla permite eliminar una carga individual con confirmación,
restando sus kilómetros del total. Bloques permite apuntar ejercicios por día,
registrar lo realizado, marcarlos como completados y reutilizar textos anteriores;
se muestran semana actual, siguiente y anteriores. Los datos viven en la sesión.

La semana actual o anterior puede aceptarse y reabrirse; la aceptación es una
marca manual, no bloquea la edición. Existe una lista independiente de plantillas
que pueden crearse, reutilizarse y eliminarse sin cambiar ejercicios planificados.

Verificación: `:session-core:test :app:assembleDebug :app:lintDebug` finalizó
correctamente. Se probó guardar y reabrir ejercicios, plantillas y aceptación,
así como eliminar una carga de kilómetros. Después se regeneró el APK con un
ajuste menor de idioma. Pendiente validación de interfaz en dispositivo real.
