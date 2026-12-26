# Seguridad y permisos

## Permisos declarados

| Permiso | Motivo |
| :--- | :--- |
| `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE` | Conexiones P2P y regla "solo Wi-Fi". |
| `CHANGE_WIFI_MULTICAST_STATE` | Descubrimiento local (broadcast/multicast). |
| `MANAGE_EXTERNAL_STORAGE` (+ `READ/WRITE_EXTERNAL_STORAGE` legacy) | El core de Go necesita rutas POSIX reales; SAF no es viable para sincronización bidireccional. |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC` | Servicio en primer plano tipo `dataSync`. |
| `POST_NOTIFICATIONS` | Notificación del servicio, invitaciones y confirmaciones (Android 13+). |
| `RECEIVE_BOOT_COMPLETED` | Arranque automático. |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, `WAKE_LOCK` | Evitar que Doze mate el proceso nativo. |

La pantalla **Ajustes → Transparencia y permisos** explica cada uno al usuario (`PermissionsScreen`).

> `MANAGE_EXTERNAL_STORAGE` requiere justificación en la revisión de Google Play (categoría "sincronización de archivos").

## Superficie de red local

- El core escucha la GUI/REST solo en `127.0.0.1:{puerto}` (HTTP). `network_security_config.xml` permite cleartext únicamente para `127.0.0.1` y `localhost`.
- La app se autentica con `X-API-Key` (UUID aleatorio en `SharedPreferences("syncthing_daemon")`, almacenamiento privado de la app). El core acepta esa cabecera sin pasar por la autenticación de usuario.
- La GUI/REST está protegida con usuario y contraseña (ver abajo).
- El `TrustManager`/`HostnameVerifier` permisivo de `SyncthingApi` solo tendría efecto con HTTPS; hoy la GUI es HTTP en loopback. No reutilizar ese cliente para hosts externos.

### Credenciales de la GUI

Sin `user`/`password` en la config de la GUI, el core **no exige autenticación** (`GUIConfiguration.IsAuthEnabled()`), solo CSRF, y el token CSRF se obtiene con un `GET` a la propia GUI. Cualquier otra app instalada con permiso `INTERNET` podría abrir `http://127.0.0.1:{puerto}` y controlar el motor (añadir dispositivos, compartir carpetas).

Mitigación implementada (`SyncthingRepository.ensureGuiCredentials()`):

1. Cada vez que el motor pasa a `ACTIVE` se consulta `GET /rest/config/gui`. Si no hay usuario (y no se usa LDAP), se genera una contraseña aleatoria de 32 caracteres (`GuiCredentials.generatePassword()`, `SecureRandom`, alfabeto sin caracteres ambiguos), se persiste con `commit()` y se envía con `PATCH /rest/config/gui {user: "neosyncthing", password}`. El core la guarda como hash bcrypt.
2. La app sigue operando con `X-API-Key`; las demás apps reciben `401` en `/rest` y la pantalla de login en la GUI.
3. "Abrir interfaz web" muestra antes un diálogo con usuario y contraseña copiables (`WebUiCredentialsDialog`; el portapapeles marca la contraseña como sensible en Android 13+).
4. Si el usuario cambia el usuario desde la Web GUI, la app olvida las credenciales guardadas y no vuelve a tocarlas.

La contraseña se guarda en `SharedPreferences` privadas, al mismo nivel que la API key (el sandbox de Android impide que otras apps las lean; `EncryptedSharedPreferences` está deprecado y no aporta frente a ese modelo de amenaza).

La API key se entrega al core por la variable de entorno `STGUIAPIKEY`, no por argumento: `/proc/<pid>/environ` solo es legible por el mismo UID, mientras que `/proc/<pid>/cmdline` es legible por otras apps en Android < 7 y además se registraba en logcat.

## Componentes exportados

| Componente | Exportado | Notas |
| :--- | :--- | :--- |
| `MainActivity` | Sí | Launcher y deep links de emparejamiento. Los parámetros `id`/`name` solo prellenan el diálogo de emparejamiento; el usuario confirma. |
| `SyncthingService` | No | |
| `BootReceiver`, `NotificationActionReceiver` | No | Las acciones de notificación usan `PendingIntent` inmutables. |
| `FileProvider` | No | `external-path "."` para abrir conflictos/versiones con apps externas; solo concede URIs puntuales con `FLAG_GRANT_READ_URI_PERMISSION`. |

## Invitaciones

- Dispositivos y carpetas entrantes requieren confirmación explícita en un modal con advertencias de confianza y consumo de almacenamiento (`PendingInvitationDialogs.kt`).
- `autoAcceptFolders` está desactivado por defecto; activarlo permite al par crear carpetas sin preguntar.
- Rechazar una carpeta la añade a `ignoredFolders` del dispositivo (recuperable desde **Ajustes → Carpetas ignoradas**).

## Datos

- `android:allowBackup="false"`: ni la config del motor ni las claves TLS van a las copias de seguridad de Google.
- La bitácora de Actividad vive solo en memoria.
