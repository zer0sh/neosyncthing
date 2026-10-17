# Guia de Diseno UI/UX: NeoSyncthing para Android (Material Design 3 & Material You)

## 1. Fundamentos y Filosofia de Diseno
* **Claridad operativa**: El usuario debe entender en menos de 2 segundos si sus archivos estan sincronizados, transfiriendose o detenidos.
* **Respeto a las pautas de Android**: Adopcion estricta de Material Design 3 (M3) y Material You (colores dinamicos extraidos del fondo de pantalla en Android 12+), soporte para modo AMOLED y selector de temas personalizables.
* **Control tecnico simplificado**: Mantener la potencia y descentralizacion de protocolos tipo Syncthing sin abrumar con cadenas hash largas ni rutas tecnicas innecesarias en primer plano.

---

## 2. Sistema de Diseno y Motor de Temas

### 2.1 Presets de Tema Disponibles
1. **Material You Dinamico (Predeterminado)**: Extraccion reactiva de paletas desde el wallpaper del dispositivo (Android 12+ monet engine).
2. **Oscuro AMOLED**: `#111318` negro profundo para optimizar autonomia en pantallas OLED.
3. **Midnight Indigo**: `#0F172A` azul noche con acentos índigo `#818CF8`.
4. **Emerald Forest**: `#0A1F18` verde bosque con acentos esmeralda `#34D399`.
5. **Cyber Violet**: `#181024` purpura espacial con acentos neon `#C084FC`.

### 2.2 Paleta de Color Base (Modo Oscuro AMOLED)
* **Background (`surface`)**: `#111318` (Gris casi negro neutro, apto para OLED).
* **Surface Container / Tarjetas (`surface-variant`)**: `#1D2024` con bordes sutiles `#2C3036`.
* **Primary (Acentos / Acciones)**: `#388BFD` (Azul electrico accesible).
* **Estados Semanticos**:
  * **Sincronizado / En linea**: `#2EA043` (Verde esmeralda).
  * **Sincronizando / Activo**: `#388BFD` (Azul primario).
  * **Pausado / Advertencia**: `#D29922` (Ambar calido).
  * **Desconectado / Error**: `#7D8590` (Gris neutro) / `#F85149` (Rojo suave).

---

## 3. Especificacion de Pantallas

### 3.1 Pantalla 1: Resumen Global (Home)
* **Objetivo**: Panel de control operativo general; evita duplicar listas extensas.
* **Top App Bar**:
  * Titulo "NeoSyncthing", selector rapido de temas (icono paleta), boton de refresco y ajustes.
* **Card de Estado Global (Hero)**:
  * Anillo de progreso / barra de sincronizacion activa.
  * Tasa de transferencia actual (ej. `2.4 MB/s subida | 850 KB/s bajada`).
  * Boton directo de accion: "Pausar todo" / "Reanudar todo".
* **Seccion "Mis Carpetas"**:
  * Resumen compacto de las carpetas sincronizadas con estado porcentual y dispositivos vinculados.
* **Seccion "Dispositivos Conectados"**:
  * Tarjetas compactas mostrando dispositivos conectados, estado en linea y boton rapido de anadir.

### 3.2 Pantalla 2: Mis Carpetas (Folders)
* **Top App Bar**: Titulo "Mis Carpetas", boton de busqueda y boton pill `+` para mapear nueva carpeta.
* **Estructura de Tarjeta de Carpeta**:
  * **Cabecera**: Icono de carpeta en contenedor redondeado + Nombre descriptivo (ej. "Documentos de Trabajo") + Menu contextual (`⋮`).
  * **Subtexto tecnico**: Ruta local truncada (`/storage/emulated/0/...`) en estilo monospaced tenue.
  * **Cuerpo de estado**:
    * Barra de progreso horizontal si esta en transferencia activa.
    * Indicador de texto con icono de estado: "Sincronizado" (check verde), "Sincronizando", "Pausado" o "Solo envio".
  * **Footer de tarjeta**:
    * Dispositivos compartidos (etiqueta: "Compartido con: X dispositivos").
    * Tamano total en disco (ej. `4.2 GB`).

### 3.3 Pantalla 3: Dispositivos (Network Peers)
* **Top App Bar**: Titulo "Dispositivos", boton pill `+` para vincular y menu contextual.
* **Tarjeta destacada de "Este Dispositivo"**:
  * Nombre del equipo local, badge identificador "Este dispositivo", estado en linea, IP local y timestamp de sincronizacion.
* **Lista de Nodos Vinculados**:
  * Icono descriptivo segun tipo (Laptop, Servidor/NAS, Movil, Tablet) en contenedor cuadrado con esquinas redondeadas.
  * Nombre del dispositivo + Badge "En linea" / "No conectado".
  * Metricas: IP local o publica, porcentaje si esta transfiriendo, ultima sincronizacion y conteo de carpetas compartidas.

### 3.4 Pantalla 4: Historial de Transferencias (History)
* **Top App Bar**: Titulo "Historial de Eventos".
* **Listado de registros**:
  * Ultimos archivos modificados, enviados o recibidos en tiempo real.
  * Conflictos resueltos y alertas del demonio.

---

## 4. Navegacion e Interaccion
* **Bottom Navigation Bar (M3)** con 4 destinos fijos:
  1. `Inicio` (Dashboard global y rendimiento).
  2. `Carpetas` (Gestion de directorios locales/remotos).
  3. `Dispositivos` (Nodos P2P y descubrimientos en red local).
  4. `Historial` (Registro de eventos, conflictos y transferencias).
* **Feedback Haptico y visual**:
  * Indicador de pildora activa (pill indicator) en el icono seleccionado de la barra inferior.
  * Tarjetas oscuras elevadas con contornos suaves sobre fondo OLED profundo.
