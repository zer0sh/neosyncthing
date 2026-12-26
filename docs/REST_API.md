# Integración con la API REST de Syncthing

Cliente: `data/SyncthingApi.kt` (Ktor + OkHttp). Base `http://127.0.0.1:{activePort}`, cabecera `X-API-Key`. Todas las funciones son `suspend`, corren en `Dispatchers.IO` y devuelven `Result<T>`/`Boolean` sin lanzar excepciones.

Configuración del cliente:

- `readTimeout = 45 s` (mayor que el `timeout=25` del long-polling).
- JSON con `ignoreUnknownKeys`, `coerceInputValues` y `encodeDefaults = true` (los `POST` de entidades nuevas envían explícitamente valores como `ignorePerms = true`).
- `TrustManager` permisivo: solo aplica a loopback; ver [SECURITY.md](SECURITY.md).

## PUT vs PATCH

En el core (`lib/api/confighandler.go`):

| Método | Base sobre la que se aplica el cuerpo |
| :--- | :--- |
| `PUT /rest/config/folders/{id}` | `DefaultFolder()` → **resetea** todo campo no enviado. |
| `PUT /rest/config/devices/{id}` | `DefaultDevice()` → idem. |
| `PATCH /rest/config/{folders,devices}/{id}` | Config actual → solo cambia lo enviado. |
| `PATCH /rest/config/options` | Opciones actuales. |
| `POST /rest/system/config` | **Reemplaza la config completa** (incluida GUI/API key). |

Los modelos Kotlin solo cubren una parte de los campos, así que **toda modificación de una entidad existente se hace con `PATCH` y un `JsonObject` explícito** (`patchFolder`, `patchDevice`, `patchOptions`). Las listas anidadas se reconstruyen desde el JSON crudo para conservar campos no modelados:

- `setFolderDevices()` → `ConfigJson.mergeFolderDevices()` mantiene `encryptionPassword`/`introducedBy` de los dispositivos que siguen compartidos.
- `addIgnoredFolder()/removeIgnoredFolder()` editan `ignoredFolders` sobre el JSON del dispositivo.
- `updateFolder()` solo reescribe `versioning` si cambia el tipo (no pisa parámetros personalizados desde la Web GUI).

`PUT` y `POST /rest/system/config` no se usan.

## Endpoints utilizados

| Endpoint | Método | Uso |
| :--- | :--- | :--- |
| `/rest/system/ping` | GET | Espera de arranque del motor. |
| `/rest/system/status` | GET | ID local, uptime, salud. |
| `/rest/system/config` | GET | Carpetas y dispositivos (solo lectura). |
| `/rest/system/connections` | GET | Estado de conexión y contadores de bytes. |
| `/rest/system/discovery` | GET | Dispositivos cercanos. |
| `/rest/system/pause`, `/rest/system/resume` | POST | Pausa global o por `device`. |
| `/rest/system/shutdown` | POST | Apagado ordenado. |
| `/rest/config/folders` | POST | Alta de carpeta. |
| `/rest/config/folders/{id}` | GET / PATCH / DELETE | Detalle, edición/pausa, baja. |
| `/rest/config/devices` | GET / POST | Listado y alta de dispositivo. |
| `/rest/config/devices/{id}` | GET / PATCH / DELETE | Detalle, renombrar/autoaceptar/ignorados, baja. |
| `/rest/config/options` | GET / PATCH | Red del motor (relays, anuncios, NAT, límites). |
| `/rest/config/gui` | GET / PATCH | Fijar usuario/contraseña de la GUI si no existen (ver [SECURITY.md](SECURITY.md#credenciales-de-la-gui)). Cambiar la GUI reinicia su servidor HTTP: el long-polling espera 2 s y reintenta. |
| `/rest/cluster/pending/devices` | GET / DELETE | Invitaciones de dispositivo. |
| `/rest/cluster/pending/folders` | GET / DELETE | Invitaciones de carpeta. |
| `/rest/db/completion` | GET | % sincronizado por carpeta. |
| `/rest/db/status` | GET | Estado, bytes y archivos globales (si `perf_global_stats`). |
| `/rest/db/scan` | POST | Reescaneo. |
| `/rest/db/need` | GET | Archivos pendientes (paginado, 100). |
| `/rest/db/ignores` | GET / POST | Reglas `.stignore`. |
| `/rest/stats/folder` | GET | Último archivo/escaneo por carpeta. |
| `/rest/events` | GET | Long-polling general. |
| `/rest/events/disk` | GET | Long-polling de cambios en disco. |

## Eventos

`/rest/events` usa la máscara por defecto del core, que **excluye** `LocalChangeDetected` y `RemoteChangeDetected`; esos solo llegan por `/rest/events/disk`.

| Evento | Reacción |
| :--- | :--- |
| `DeviceConnected`, `DeviceDisconnected` | Refresca conexiones. |
| `ConfigSaved`, `PendingFoldersChanged`, `FolderRejected` | Refresca config e invitaciones (dispara notificaciones de invitaciones nuevas). |
| `StateChanged`, `FolderCompletion`, `FolderSummary`, `LocalIndexUpdated`, `RemoteIndexUpdated` | Refresca estado de carpetas. |
| `ItemStarted` | Actividad: entrada entrante "en curso". |
| `ItemFinished` | Actividad: reemplaza la entrada en curso; `error != null` → error; nombre `.sync-conflict-` → conflicto. |
| `LocalChangeDetected` (disk) | Actividad: cambio local saliente. |

`ItemStarted/ItemFinished` solo se emiten al **aplicar cambios remotos** (puller), por eso se clasifican como entrantes. La bitácora (`data/activity/ActivityLog.kt`) se limita a 200 entradas en memoria y no se persiste.
