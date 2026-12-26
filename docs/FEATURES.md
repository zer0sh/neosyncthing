# Funcionalidades y su implementación

Referencia rápida de cada funcionalidad visible: dónde vive y qué endpoints usa.

## Inicio

| Elemento | Archivo | Datos |
| :--- | :--- | :--- |
| Tarjeta de estado global (progreso, velocidad, pausar/reanudar todo, detalle de última sincronización por carpeta) | `components/HeroStatusCard.kt` | `overallProgress`, `downloadSpeed/uploadSpeed`, `/rest/stats/folder`. |
| Resumen de estadísticas | `components/StatsSummaryCard.kt` | `/rest/db/status` (si `perf_global_stats`). |
| Menú ⋮: Interfaz web, **Actividad**, Registro de eventos, Tema y apariencia, Apagar/Iniciar servicio | `screens/HomeScreen.kt` | |
| Interfaz web: diálogo previo con usuario/contraseña copiables | `components/WebUiCredentialsDialog.kt` | `GuiCredentials` (ver [SECURITY.md](SECURITY.md#credenciales-de-la-gui)) |

## Actividad (TODO Fase 6)

- Pantalla completa `screens/ActivityScreen.kt`, accesible desde el menú ⋮ de Inicio.
- Fuente: `SyncthingRepository.activity` (`StateFlow<List<ActivityEntry>>`), alimentado por `ItemStarted`, `ItemFinished` y `LocalChangeDetected`.
- Muestra nombre, carpeta, tiempo relativo, dirección (recibido / cambio local enviado), acción, tamaño en disco y error.
- Filtros con contador: Todo, Completados, En curso, Errores, Conflictos (`ActivityLog.filter`). Botón para limpiar.
- Requiere **Registro de transferencias en vivo** (`perf_live_history`, incluido en el perfil Titán); si está apagado, la pantalla ofrece activarlo.

## Carpetas

| Funcionalidad | Archivo | Endpoints |
| :--- | :--- | :--- |
| Alta con selector SAF, chips rápidos, tipo y versionado | `AddFolderDialog.kt` | `POST /rest/config/folders` |
| Edición (etiqueta, ruta, tipo, dispositivos, versionado) | `EditFolderDialog.kt` | `PATCH /rest/config/folders/{id}` |
| Pausar/Reanudar, reescanear, eliminar | `FolderCard.kt` | `PATCH {paused}`, `POST /rest/db/scan`, `DELETE` |
| Abrir en el explorador del sistema (subruta exacta) | `ui/util/FileOpener.kt` | `DocumentsContract.buildDocumentUri` + fallbacks |
| Archivos pendientes | `FolderNeedDialog.kt` | `/rest/db/need` |
| Patrones `.stignore` | `FolderIgnoresDialog.kt` | `/rest/db/ignores` |
| Conflictos `.sync-conflict-*` | `FolderConflictsDialog.kt` | Escaneo local de disco + `/rest/db/scan` |
| Papelera `.stversions` (restaurar/vaciar) | `FolderTrashDialog.kt` | Operaciones locales + `/rest/db/scan` |
| Invitaciones de carpeta | `PendingFolderCard.kt` → `PendingFolderInvitationDialog` | `/rest/cluster/pending/folders` |

### Apertura en el explorador (TODO 9.5)

Antes se construía la URI con `Uri.parse("content://…/document/primary:$ruta")`: los `/` sin codificar partían el `documentId` y DocumentsUI abría la raíz. Ahora:

1. `FileOpener.primaryDocumentId()` → `primary:Syncthing/Fotos`.
2. `ACTION_VIEW` con `DocumentsContract.buildDocumentUri(...)` y MIME `vnd.android.document/directory`.
3. Si no hay handler: `ACTION_OPEN_DOCUMENT` con `EXTRA_INITIAL_URI` (API 26+) en esa subruta.
4. Último recurso: `file://` + `resource/folder` para exploradores de terceros.

## Dispositivos

| Funcionalidad | Archivo | Endpoints |
| :--- | :--- | :--- |
| Tarjeta "Este dispositivo", copiar ID, QR (ZXing) y compartir imagen | `DeviceCard.kt`, `ShowDeviceQrDialog.kt` | `/rest/system/status` |
| Emparejar (validación Base32, autoemparejamiento bloqueado) | `PairDeviceDialog.kt` | `POST /rest/config/devices` + `setFolderDevices` |
| Dispositivos cercanos | `NearbyDevicesDialog.kt` | `/rest/system/discovery` |
| Renombrar y autoaceptar carpetas | `EditDeviceDialog.kt` | `PATCH /rest/config/devices/{id}` |
| Pausar/Reanudar, eliminar | `DeviceCard.kt` | `/rest/system/pause|resume?device=`, `DELETE` |
| Invitaciones de dispositivo | `PendingDeviceCard.kt` → `PendingDeviceInvitationDialog` | `/rest/cluster/pending/devices` |
| Deep links `…/pair?id=&name=` | `MainActivity.handleIntent` | |

## Invitaciones (TODO 9.3 y 9.4)

1. El core emite `PendingFoldersChanged`/`ConfigSaved`; el repositorio compara con el estado anterior y lanza una notificación de invitación (canal HIGH) para cada nueva.
2. En la app, las tarjetas pendientes abren un **modal de revisión** con datos del origen y avisos:
   - Dispositivo: confianza y riesgo de llenar el almacenamiento; conmutador *Autoaceptar carpetas* (OFF por defecto).
   - Carpeta: ruta local real de destino (`PendingFolderPaths.resolve`) y aviso de consumo de espacio.
3. Al aceptar (modal o acción de la notificación) se crea la entidad, se descarta la invitación y se emite una **notificación de confirmación** en el canal *Eventos de sincronización*.
4. Rechazar una carpeta la marca como ignorada para ese dispositivo.

## Ajustes

Categorías en `screens/SettingsScreen.kt`: Transparencia y privacidad, Identidad del dispositivo, Apariencia/idioma, Reglas de sincronización (Wi-Fi/carga), **Red del motor**, Perfiles de rendimiento, Carpetas ignoradas, Motor Syncthing (estado, puerto, diagnóstico, logs).

### Red del motor (TODO B.1)

`components/DaemonNetworkSettings.kt`. Lee `GET /rest/config/options` al expandirse (solo con el motor activo) y escribe con `PATCH` al pulsar Guardar:

| Control | Opción del core |
| :--- | :--- |
| Relays | `relaysEnabled` |
| Descubrimiento local | `localAnnounceEnabled` (sincronizado con el perfil de rendimiento) |
| Descubrimiento global | `globalAnnounceEnabled` |
| Atravesar NAT | `natEnabled` |
| Límite de subida / bajada (KiB/s, 0 = sin límite) | `maxSendKbps` / `maxRecvKbps` |
