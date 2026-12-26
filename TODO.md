# Plan de Implementacion Funcional: NeoSyncthing para Android (TODO.md)

Este documento define la hoja de ruta y el desglose modular por caracteristicas funcionales para conectar el motor nativo de Syncthing con la interfaz de usuario Material Design 3 y Material You de NeoSyncthing.

---

## Estado Global del Proyecto

- [x] **Arquitectura y Core Nativo**: Binarios de Syncthing compilados para 4 arquitecturas (`arm64-v8a`, `armeabi-v7a`, `x86_64`, `x86`).
- [x] **Sistema de Compilacion**: Makefile centralizado con comandos de compilacion, empaquetado y despliegue por ADB.
- [x] **Diseno y UI Base**: Componentes Material Design 3 AMOLED y navegacion fija de 4 pestañas completada.
- [x] **Funcionalidad y Reactividad**: Servicio en segundo plano, cliente REST (escrituras via `PATCH`) y estado reactivo con `StateFlow` elevado en `MainActivity`.
- [x] **Documentacion Tecnica**: Arquitectura, motor nativo, API REST, seguridad, i18n, build y problemas conocidos en [`docs/`](docs/README.md).

---

## Caracteristicas y Fases de Implementacion

### Fase 1: Ciclo de Vida del Demonio y Servicio en Segundo Plano (Core & Lifecycle)
*Objetivo: Lograr que el motor nativo de Syncthing arranque de forma limpia, extraiga su configuracion y se mantenga ejecutandose como Foreground Service respetando el ciclo de vida de Android.*

- [x] **1.1 Permisos de Sistema y Almacenamiento**:
  - Implementar flujo de solicitud de permisos en tiempo de ejecucion (`POST_NOTIFICATIONS` en Android 13+ y gestion de almacenamiento).
  - Gestionar solicitud de exencion de optimizacion de bateria (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`).
- [x] **1.2 Inicializacion del Demonio y Extraccion de API Key**:
  - Verificar generacion de `config.xml` y certificados TLS al primer arranque.
  - Invocacion CLI nativa Syncthing v2.x (`serve`, `--home`, `--gui-address`, `--gui-apikey`).
  - Clave API persistente en SharedPreferences para autenticacion inmediata.
- [x] **1.3 Foreground Service y Notificacion M3**:
  - Notificacion persistente de bajo consumo con estado en vivo ("Sincronizando...", "En espera").
  - Botones de accion directa en la notificacion: "Pausar" / "Detener".
  - Manejo de reinicio automatico del servicio tras el arranque del sistema (`BootReceiver`).

---

### Fase 2: Repositorio Central y Cliente REST Reactivo (Data & State Management)
*Objetivo: Disponer de una capa de datos desacoplada que consulte la API REST local de Syncthing y exponga flujos de estado (StateFlow) a toda la interfaz.*

- [x] **2.1 Ampliacion de Endpoints en SyncthingApi**:
  - Estado y salud del nodo: `/rest/system/status`, `/rest/system/ping`, `/rest/system/version`.
  - Configuracion de carpetas y dispositivos: `GET /rest/system/config`, `PUT /rest/system/config`.
  - Conexiones y ancho de banda: `/rest/system/connections`.
  - Porcentaje de sincronizacion: `/rest/db/completion`.
  - Control de pausas globales y por elemento: `/rest/system/pause`, `/rest/system/resume`.
- [x] **2.2 Motor de Eventos en Tiempo Real (Long-Polling)**:
  - Consumo continuo de `/rest/events` con timeout y since para reaccionar inmediatamente ante cambios de estado, conexion de nodos y transferencias sin sobrecargar la CPU.
- [x] **2.3 SyncthingRepository**:
  - Repositorio unificado que orqueste llamadas API, almacenamiento local y emision reactiva de datos mediante `StateFlow`.

---

### Fase 3: Pantalla 1 - Inicio / Dashboard Dinamico (Home Feature)
*Objetivo: Conectar la pantalla principal con datos reales del demonio y permitir control operativo inmediato.*

- [x] **3.1 HomeViewModel y Binding Reactivo**:
  - Vincular `HeroStatusCard` con la velocidad real de subida/bajada y el estado de salud del daemon.
  - Implementar accion del boton "Pausar todo" / "Reanudar todo" enviando peticiones a la API REST.
- [x] **3.2 Listados Resumidos en Home**:
  - Cargar las carpetas sincronizadas y su progreso real.
  - Mostrar tarjetas compactas de dispositivos actualmente conectados con indicador verde en vivo.
- [x] **3.3 Control de Estado del Servicio**:
  - Conmutador manual para encender o apagar el motor Syncthing desde la barra superior y hero card.

---

### Fase 4: Pantalla 2 - Gestion Integral de Carpetas (Folders Feature)
*Objetivo: Permitir al usuario visualizar, pausar, anadir y configurar directorios sincronizados en el telefono.*

- [x] **4.1 FoldersViewModel**:
  - Listado dinamico de carpetas obtenidas desde `/rest/system/config` y `/rest/config/folders`.
  - Calculo de estado porcentual y tamano real consumido en disco.
  - Vistas de estado vacio (Empty State) para Home y FoldersScreen.
- [x] **4.2 Dialogo / Pantalla para Anadir Carpeta**:
  - Selector nativo de directorio en almacenamiento interno o tarjeta SD via SAF (OpenDocumentTree).
  - Chips rapidos de sugerencia (Documents, Download, Camera, Music, Pictures).
  - Asignacion de identificador unico (`id`) y etiqueta amigable (`label`).
  - Selector de modo de sincronizacion (`sendreceive`, `sendonly`, `receiveonly`).
  - Lista de verificacion (checkboxes) para asignar dispositivos vinculados a la carpeta.
- [x] **4.3 Acciones por Carpeta**:
  - Menu contextual Material 3: Pausar/Reanudar carpeta individual, forzar escaneo en disco (`/rest/db/scan`), y desvincular carpeta con dialogo de confirmacion.
  - Limpieza automatica de lock huerfano en `SyncthingRunner` para recuperacion tras reinicio o actualizacion de app.

---

### Fase 5: Pantalla 3 - Nodos y Dispositivos P2P (Devices Feature)
*Objetivo: Permitir el descubrimiento, vinculacion y monitoreo de dispositivos remotos (PC, NAS, otros moviles).*

- [x] **5.1 DevicesViewModel**:
  - Mostrar la tarjeta de "Este Dispositivo" con el ID local real, boton de copiar al portapapeles y generacion de codigo QR para compartir con ZXing.
  - Listado de dispositivos vinculados con estado de conexion, IP remota, contador de carpetas compartidas e indicador de estado.
  - Aclaracion grafica y textual del flujo oficial de emparejamiento (uso del lector interno de Syncthing).
- [x] **5.2 Dialogo para Vincular Nuevo Dispositivo**:
  - Formulario para ingresar el Device ID (con validacion de longitud y caracteres Base32 de Syncthing).
  - Asignacion de nombre descriptivo / alias y configuracion de direcciones (dynamic).
  - Seleccion de carpetas compartidas inicialmente con el nuevo nodo.
- [x] **5.3 Acciones de Dispositivo**:
  - Pausar/Reanudar comunicacion con un dispositivo concreto.
  - Eliminar dispositivo emparejado con dialogo de confirmacion.

---

### Fase 6: Pantalla 4 - Historial y Registro de Actividad (History Feature)
*Objetivo: Presentar una bitacora clara de transferencias, conflictos y eventos del sistema.*

> La pestana Historial se reemplazo por Ajustes; la bitacora vive ahora en la pantalla completa **Actividad** (menu `⋮` de Inicio).

- [x] **6.1 Bitacora de Actividad** (`ActivityScreen` + `SyncthingRepository.activity`, sin ViewModel, igual que el resto de pantallas):
  - Procesa `ItemStarted`/`ItemFinished` de `/rest/events` y `LocalChangeDetected` de `/rest/events/disk` (`data/activity/ActivityLog.kt`).
  - Lista cronologica con tiempo relativo, direccion (recibido / cambio local enviado), accion y tamano en disco. Maximo 200 entradas en memoria.
  - Respeta el conmutador "Registro de transferencias en vivo" (`perf_live_history`) y ofrece activarlo desde la propia pantalla.
- [x] **6.2 Filtros y Limpieza**:
  - Chips con contador: todo, completados, en curso, errores y conflictos (`.sync-conflict-`). Boton para limpiar la bitacora.

---

### Fase 7: Optimizaciones de Red y Energia (Settings & Polishing)
*Objetivo: Garantizar autonomia de bateria y preparacion tecnica para Google Play.*

- [x] **7.1 Condiciones de Red y Energia**:
  - Opcion "Solo sincronizar en redes Wi-Fi" (monitoreada via NetworkCallback).
  - Opcion "Solo sincronizar mientras el dispositivo este conectado a la corriente" (monitoreada via BatteryReceiver).
- [x] **7.2 Validacion con Dispositivo Real / Emulador**:
  - Verificacion de flujo completo de sincronizacion de archivos entre dos nodos.

---

### Fase 8: Internacionalizacion Completa y Rendimiento Ligero (i18n & Lightweight Performance)
*Objetivo: Soporte multilingüe profesional con fallback nativo en ingles y optimizacion de fotogramas para SoC de gama baja.*

- [x] **8.1 Arquitectura i18n con Fallback**:
  - Idioma base estandar en ingles en `values/strings.xml`.
  - Inicializacion de `values-es/strings.xml` con los 10 terminos cardinales (pestañas, estados principales y acciones globales).
  - Fallback automatico a ingles para terminos no localizados.
- [x] **8.2 Traduccion Completa al Espanol y Multiidioma**:
  - ~550 textos extraidos a recursos: ingles base en `values/` y espanol con ortografia completa en `values-es/`, separados por modulo (`strings_<modulo>.xml`).
  - Notificaciones, errores del motor, tiempos relativos y plurales (`<plurals>`) tambien localizados.
  - Estructura para nuevos idiomas: `generateLocaleConfig` (selector de idioma por app en Android 13+) y guia en [`docs/I18N.md`](docs/I18N.md).
- [x] **8.3 Optimizacion Base para Dispositivos de Bajos Recursos**:
  - Anotacion `@Immutable` en modelos de interfaz para habilitar el skipping en recomposiciones de Compose.
  - Implementacion de `key` unicas en todos los `LazyColumn` (`HomeScreen`, `FoldersScreen`, `DevicesScreen`, `HistoryScreen`).
  - Reubicacion de listas estaticas de muestra fuera del ciclo composable para evitar churn de memoria y pausas de Garbage Collector.
- [ ] **8.4 Compilacion Optimizada y Perfiles de Rendimiento** *(pospuesto: requiere dispositivo/emulador para generar los perfiles)*:
  - Generacion de Baseline Profiles para acelerar el arranque en frio y reducir el consumo de CPU.
  - Pruebas comparativas de fluidez con R8 minification habilitado frente a builds de depuracion.

---

### Backlog de Nuevas Funcionalidades (Encoladas para Proximas Iteraciones)

- [x] **B.1 Ajustes Globales de Red del Daemon** (Ajustes → Red del motor, `DaemonNetworkSettings.kt`):
  - Opciones de `/rest/config/options` via `PATCH`: Relays (`relaysEnabled`), Anuncio Local (`localAnnounceEnabled`), Anuncio Global (`globalAnnounceEnabled`) y Perforacion NAT (`natEnabled`).
  - Limites de tasa de transferencia: subida (`maxSendKbps`) y bajada (`maxRecvKbps`).
  - Los conmutadores del perfil de rendimiento "Monitoreo en disco" (`fsWatcherEnabled`) y "Busqueda en red local" (`localAnnounceEnabled`) ahora se aplican realmente al motor.
- [x] **B.2 Archivos Pendientes y Faltantes por Carpeta**:
  - Visor detallado con `/rest/db/need` para ver la lista de archivos que faltan por descargarse, en cola y su estado.
- [x] **B.3 Patrones de Ignorado (`.stignore`) por Carpeta**:
  - Editor y visor de reglas de exclusion mediante `/rest/db/ignores` y chips rapidos preconfigurados.
- [x] **B.4 Politicas de Versionado de Archivos**:
  - Opciones de archivado y versionado por carpeta (`trashcan`, `simple`, `staggered`, desactivado) en creación y edición.
- [x] **B.5 Detector y Gestor de Conflictos (`.sync-conflict`)**:
  - Escaneo de archivos conflictivos, visualización de rutas relativas, apertura y purga individual o masiva con reescaneo automático.
- [x] **B.6 Visor y Restaurador de Papelera (`.stversions`)**:
  - Exploración de versiones archivadas y archivos eliminados, botón de restauración a ruta original con 1 toque, visor y vaciado de papelera.

---

### Fase 9: Mejoras Operativas, Invitaciones y UX Avanzada (Bugs y Pedidos Actuales)

- [x] **9.1 (Paso 1.B) Descolapso y Detalle de Última Sincronización en Home**:
  - En la tarjeta principal de estado (`HeroStatusCard` / indicador "Synced" / círculo de progreso):
  - Mostrar leyenda de resumen: `Última sincronización - [Carpeta]`.
  - Al pulsar sobre el círculo o "Synced", expandir/descolapsar una lista desplegable con el detalle por carpeta indicando su tiempo relativo: `[Carpeta] - Hace X horas, minutos, segundos`.
- [x] **9.2 (Paso 1.A) Edición de Dispositivo (Renombrar y Autoaceptar)**:
  - Diálogo de edición de dispositivo en `DevicesScreen`:
  - Permitir editar el nombre/alias del dispositivo remoto.
  - Conmutador para activar/desactivar `autoAcceptFolders` (confiar en el dispositivo para aceptar carpetas automáticamente sin confirmación manual). Desactivado (OFF) por defecto.
- [x] **9.3 (Punto 2) Modales Informativos de Invitación con Advertencias** (las tarjetas pendientes abren `PendingInvitationDialogs.kt`; la carpeta muestra su ruta real de destino):
  - Modales dedicados para invitaciones entrantes tanto de dispositivos como de carpetas.
  - Tarjetas de advertencia contextual: explicar que al confiar o aceptar, el equipo remoto puede transferir archivos sin restricción a tu almacenamiento local (sin riesgo de malware directo, pero con posibilidad de agotar el espacio en disco).
- [x] **9.4 (Punto 3) Notificación de Sistema al Aceptar Sincronización** (canal "Eventos de sincronización", desde la app o desde la acción de la notificación):
  - Análisis de viabilidad y emisión de notificación en barra de estado de Android al aceptar e iniciar sincronización de nueva carpeta o dispositivo.
- [x] **9.5 (Punto 4) Corrección de Navegación a Ruta de Carpeta en Explorador**:
  - Causa: la URI se construia con `Uri.parse` sin codificar el `documentId`; los `/` truncaban la ruta y DocumentsUI abria la raiz.
  - Solucion: `DocumentsContract.buildDocumentUri` + fallback `ACTION_OPEN_DOCUMENT` con `EXTRA_INITIAL_URI` y `file://` para exploradores de terceros.

---

### Correcciones Transversales (Barrido 2026-10-19)

- [x] **C.1 Escrituras de configuracion seguras**: `PUT` de carpeta/dispositivo partia de los valores por defecto del core y borraba campos no modelados; el fallback `POST /rest/system/config` reemplazaba la config completa. Todo pasa a `PATCH` con cuerpos explicitos.
- [x] **C.2 Repositorio unico**: `SyncthingApp.repository` evita bucles de long-polling duplicados; `NotificationActionReceiver` usa `goAsync()`.
- [x] **C.3 Tests unitarios** (JUnit 4) para actividad, merge de `PATCH`, rutas de invitacion y URI del explorador.
- [x] **C.4 GUI del motor protegida**: usuario y contrasena aleatoria fijados via `PATCH /rest/config/gui` al arrancar el motor; dialogo con credenciales copiables al abrir la interfaz web.
- [x] **C.5 API key fuera de la linea de comandos**: se entrega por `STGUIAPIKEY` en el entorno (no visible en `/proc/<pid>/cmdline` ni en logcat).
- [x] **C.6 Compatibilidad real con `minSdk 21`**: core library desugaring para `java.time`; alternativas a `Process.isAlive()/destroyForcibly()` y `ConnectivityManager.activeNetwork`; guarda para la exencion de bateria. Lint `NewApi` sin errores.
- [ ] **C.7 Validacion en dispositivo Android 5–7** (arranque del binario Go, reglas Wi-Fi/carga, parada) y Baseline Profiles (8.4). Ver [`docs/KNOWN_ISSUES.md`](docs/KNOWN_ISSUES.md).


---

### Fase 10: Rediseno del Sistema de Temas

- [x] **10.1 Nuevos esquemas Material 3**: Material You se mantiene; OLED negro puro con azules claros estilo Android puro (`#A6C8FF`); presets nuevos desde cero (Terracota, Lavanda, Salvia, Grafito) con variante clara y oscura que siguen al sistema.
- [x] **10.2 Generacion reproducible**: `scripts/generate_themes.py` (Material Color Utilities, HCT) escribe `ui/theme/ColorSchemes.kt` y falla si algun par de roles no cumple WCAG AA.
- [x] **10.3 Colores de estado adaptativos**: verde/azul/ambar/rojo/gris con variante clara y oscura (≥4.5:1 en todos los esquemas); alias de texto mapeados a roles M3.
- [x] **10.4 Barras del sistema y arranque**: iconos de status/navigation bar segun el tema efectivo; ventana base oscura en modo noche (sin destello blanco).

---

### Fase 12: Estabilizacion en Dispositivos Reales y Refinamiento de UX

- [x] **12.1 Persistencia de identidad y nombre de equipo en onboarding**: Al mantener el nombre sugerido durante el tour (`Build.MODEL`), la preferencia se almacena en SharedPreferences (`device_name`) y se sincroniza al arrancar el motor (`ensureLocalDeviceName`) vía `/rest/config/devices`, evitando que Syncthing lo sobreescriba con el hostname del sistema (`localhost`).
- [x] **12.2 Resolucion de rutas y explorador de archivos en tablets**: Resolucion automatica de rutas relativas hacia almacenamiento primario (`/storage/emulated/0`), soporte de intent prioritario para Samsung My Files (`samsung.myfiles.intent.action.LAUNCH_MY_FILES`) y captura segura de excepciones en `FileOpener.tryStart` para prevenir fallos por `FileUriExposedException`.
- [x] **12.3 Seleccion manual y nueva sugerencia en dialogo de carpetas**: Inclusion de sugerencia rapida para libros (`Documents/Books`), divisor visual con texto *"O elige manualmente"* y texto explicativo de apoyo en el campo de texto de ruta.
- [x] **12.4 Contraste accesible en acciones del dispositivo local**: Reemplazo de `FilledTonalButton` por `Button` primario solido ("Mostrar QR") y `OutlinedButton` con borde definido de 1.5 dp y fondo de superficie ("Copiar ID"), garantizando contraste de alta legibilidad en todos los temas.
