# Arquitectura Android

## Módulos

```text
kore_android/
  session-core/   contrato JSON, validación y persistencia atómica
  app/            Compose, navegación y adaptadores Android
```

`session-core` no depende de Android. La interfaz consume sus proyecciones y operaciones; no mantiene un modelo paralelo.

## Persistencia

La sesión `*.kore.json` es la fuente canónica de perfil, actividades normalizadas, museo, marcas y zapatillas. El FIT original se conserva como adjunto privado; la sesión solo guarda una proyección compacta con un máximo de 350 puntos de ruta, 160 muestras de ritmo, 160 muestras de frecuencia cardiaca y resúmenes por kilómetro, además de vueltas y métricas agregadas.

No existe PostgreSQL ni backend en esta rama. La aplicación usa almacenamiento privado y exportación/importación explícita. Android Backup está desactivado.

Las fotos y vídeos elegidos para el Museo se copian mediante el selector de documentos de Android a almacenamiento privado. Los FIT se guardan en `files/activity-details/<provider>/`. La sesión guarda rutas relativas y metadatos compactos; el JSON y los binarios mantienen ciclos de exportación separados por ahora.

Las credenciales personales de Suunto se cifran con una clave AES-GCM no exportable de Android Keystore y viven en preferencias privadas separadas. El refresh token rotado se persiste antes de solicitar entrenamientos. La sesión solo recibe actividades canónicas e identificadores externos.

El cliente usa OAuth refresh y Workout API v3 directamente para esta instalación personal. No es el diseño de distribución pública: mientras Suunto exija `client_secret`, una aplicación publicada no debe incorporar secretos compartidos en el APK. La app activa core-library desugaring para usar `java.time` de forma segura desde Android 24.

## Estado actual

El runtime ofrece contrato v2, migración preservadora desde v1, ciclo de zapatillas con cargas fechadas, actividades canónicas, Museo, marcas y un adaptador Suunto por día. La consulta del día descarga cada resumen y su FIT, extrae GPS, ritmos, laps y métricas agregadas y continúa aunque un FIT concreto no esté disponible. El trazado se dibuja localmente sin cartografía ni SDK externo; los mapas con calles quedan como evolución explícita.
