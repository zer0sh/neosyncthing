# Problemas conocidos y deuda técnica

| # | Problema | Impacto | Propuesta |
| :--- | :--- | :--- | :--- |
| 1 | ~~`minSdk = 21` con APIs de API 23/26.~~ **Resuelto en código**: *core library desugaring* para `java.time`, alternativas a `Process.isAlive()/destroyForcibly()` y `activeNetwork`; Lint `NewApi` en 0. | Falta validar en un dispositivo/emulador Android 5–7, incluido el binario Go del core. | Prueba manual de arranque, reglas Wi-Fi/carga y parada del motor en API 21–25. |
| 2 | ~~GUI/REST del core sin usuario/contraseña.~~ **Resuelto**: credenciales aleatorias al arrancar el motor. | — | Ver [SECURITY.md](SECURITY.md#credenciales-de-la-gui). |
| 3 | ~~La API key viajaba como argumento de CLI.~~ **Resuelto**: se pasa por `STGUIAPIKEY` en el entorno del proceso (solo legible por nuestro UID) y ya no aparece en logcat. | — | — |
| 4 | Baseline Profiles no generados (TODO 8.4, pospuesto). | Arranque en frío más lento en gama baja. | Módulo `:baselineprofile` + Macrobenchmark; requiere dispositivo/emulador. |
| 5 | Reconciliación de perfiles de rendimiento al arrancar el motor. | Cambios hechos en la Web GUI a `localAnnounceEnabled` o `fsWatcherEnabled` se revierten a las preferencias de la app. | Comportamiento intencional (la app es la fuente de verdad); documentado en [NATIVE_ENGINE.md](NATIVE_ENGINE.md#perfiles-de-rendimiento). |
| 6 | La bitácora de Actividad es solo en memoria (máx. 200 entradas). | Se pierde al matar el proceso. | Persistir en Room si se necesita historial largo. |
| 7 | Entradas "en curso" huérfanas en Actividad. | Si el motor se detiene durante una transferencia, la entrada `ItemStarted` queda en curso hasta limpiar. | Marcar como interrumpidas al pasar el servicio a `STOPPED`. |
| 8 | Sin ViewModels; estado elevado en `MainActivity`. | `MainAppContainer` concentra callbacks de todas las pantallas. | Extraer un ViewModel por pestaña cuando crezca la lógica de pantalla. |
| 9 | `HomeScreen` registra un `OnSharedPreferenceChangeListener` en `LaunchedEffect` sin desregistrarlo. | Fuga leve y listener que puede ser recolectado (SharedPreferences guarda referencias débiles). | Usar `DisposableEffect` como en `MainActivity`/`ActivityScreen`. |
| 10 | Sin tests instrumentados ni de UI. | Los flujos con el motor real se validan a mano. | Añadir tests de integración con un core en emulador para aceptar invitaciones y pausar carpetas. |
