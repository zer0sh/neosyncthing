# Motor nativo y servicio en segundo plano

## Binario

- Origen: Syncthing oficial (`syncthing-core/`, Go) compilado con `scripts/build-native.sh` para `arm64-v8a`, `armeabi-v7a`, `x86_64` y `x86`.
- Se empaqueta como `jniLibs/<abi>/libsyncthingnative.so`. No es una librería JNI: es un ejecutable ELF con nombre `.so` para que Android lo extraiga a `nativeLibraryDir` con permiso de ejecución (`useLegacyPackaging = true`).
- Enlazado con `-Wl,-z,max-page-size=16384` para dispositivos con páginas de 16 KB (requisito de Android 15).

## SyncthingRunner

`service/SyncthingRunner.kt` lanza y detiene el proceso.

```text
libsyncthingnative.so serve \
  --home=<filesDir>/syncthing \
  --no-browser --no-restart --no-upgrade \
  --gui-address=http://127.0.0.1:<puerto> \
  --log-file=<cacheDir>/syncthing.log

# Entorno: HOME=<home>, STNOUPGRADE=1, STGUIAPIKEY=<apikey>
```

| Aspecto | Comportamiento |
| :--- | :--- |
| Home | `files/syncthing/` (config.xml, certificados TLS, índice). Se genera en el primer arranque. |
| API key | UUID aleatorio persistido en `SharedPreferences("syncthing_daemon")`; se pasa por la variable de entorno `STGUIAPIKEY` (no por CLI), así nunca hay que parsear `config.xml` ni se expone en `/proc/<pid>/cmdline`. |
| Puerto | Último puerto guardado (8384 por defecto). Si está ocupado por otra app se usa 8385. El puerto real se publica en `SyncthingService.activePort`. |
| Procesos huérfanos | Antes de arrancar recorre `/proc/*/cmdline` y mata procesos previos del binario; elimina `syncthing.lock` huérfano. |
| Parada | `destroy()` → espera 2,5 s → `destroyForcibly()` (API 26+) o SIGKILL por PID vía `/proc` (API < 26); luego espera a que se libere el puerto. Códigos 137/143 se tratan como salida limpia. |
| Logs | `cache/syncthing.log`, visible en el visor de registros de la app. |

## SyncthingService

Foreground service de tipo `dataSync`.

```mermaid
stateDiagram-v2
    [*] --> STOPPED
    STOPPED --> STARTING: start()
    ERROR --> STARTING: start()
    STARTING --> ACTIVE: ping OK (≤ 20 s)
    STARTING --> ERROR: timeout / fallo al lanzar
    ACTIVE --> ERROR: 3 fallos de /rest/system/status
    ACTIVE --> STOPPING: stop()
    STOPPING --> STOPPED: proceso finalizado
    ACTIVE --> STOPPED: salida limpia del proceso
```

- `start()` es idempotente: se ignora en `STARTING/ACTIVE/STOPPING`.
- Mantiene un `PARTIAL_WAKE_LOCK` con timeout de seguridad de 1 hora.
- Arranque automático: `BootReceiver` (`BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`) y `MainAppContainer` cuando hay permiso de almacenamiento y el onboarding terminó.

### Reglas de sincronización

`evaluateSyncRules()` se ejecuta al activarse el motor, en cambios de red (`NetworkCallback`), al conectar/desconectar el cargador y cuando el usuario cambia un ajuste (`ACTION_CHECK_RULES`):

| Preferencia | Condición de pausa |
| :--- | :--- |
| `sync_wifi_only` | No hay transporte Wi-Fi ni Ethernet. |
| `sync_charging_only` | Batería no está `CHARGING` ni `FULL`. |

La pausa usa `POST /rest/system/pause` (global) y se distingue de la pausa manual (`isPausedByRules` vs `isManuallyPaused`).

## Notificaciones

| Canal | Importancia | Uso |
| :--- | :--- | :--- |
| `syncthing_service_channel` | LOW | Notificación persistente del servicio con acciones Pausar/Reanudar y Detener. |
| `syncthing_invitations_channel` | HIGH | Invitaciones entrantes de dispositivo/carpeta con acciones Aceptar/Rechazar (`NotificationActionReceiver`). |
| `syncthing_sync_events_channel` | DEFAULT | Confirmación al aceptar una carpeta o dispositivo (desde la app o desde la notificación). |

`NotificationActionReceiver` usa `goAsync()` y el repositorio singleton, de modo que la llamada REST termina aunque la app esté cerrada.

## Perfiles de rendimiento

Los conmutadores de **Ajustes → Perfiles de rendimiento** se guardan en preferencias y los que corresponden a opciones del motor se aplican vía REST (`SyncthingRepository.applyPerformancePrefs()`), al cambiar el ajuste y en cada arranque del motor (solo escribe si hay diferencias):

| Preferencia | Efecto |
| :--- | :--- |
| `perf_fs_watcher` | `fsWatcherEnabled` de todas las carpetas (y valor inicial de las nuevas). |
| `perf_local_announce` | `options.localAnnounceEnabled`. También editable en **Red del motor**, que mantiene la preferencia sincronizada. |
| `perf_live_history` | Activa la bitácora de Actividad y el long-polling de `/rest/events/disk`. |
| `perf_global_stats` | Consulta `/rest/db/status` por carpeta para las estadísticas de Inicio. |
| `perf_animations` | Transiciones entre pestañas. |

> Al reconciliar en el arranque, la app **sobrescribe** cambios hechos desde la Web GUI en `localAnnounceEnabled` y `fsWatcherEnabled` si difieren de sus preferencias.
