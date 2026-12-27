---
title: NeoSyncthing — Sincronización P2P privada para Android
description: Cliente nativo y ligero de Syncthing para Android en Jetpack Compose y Material 3. Motor oficial Syncthing v2 en Go, sin nube, Android 5.0–15.
hide:
  - navigation
  - toc
---

<div class="neo-hero" markdown>

![Banner de NeoSyncthing](../assets/screenshots/Banner.jpeg)

# Sincronización privada y sin nube para Android

<p class="neo-tagline">
Mantén tus fotos, documentos y carpetas sincronizados directamente entre tu móvil, PC o NAS — impulsado por el <strong>motor oficial Syncthing v2 en Go</strong> y una interfaz rápida en <strong>Material Design 3</strong>.
</p>

<div class="neo-cta-row" markdown>
[:material-download: Descargar APK (Última versión)](https://github.com/zer0sh/neosyncthing/releases/latest){ .md-button .md-button--primary }
[:material-image-multiple: Ver capturas](GALLERY.md){ .md-button }
[:material-github: Código fuente](https://github.com/zer0sh/neosyncthing){ .md-button }
</div>

<p class="neo-micro">
Android 5.0 – 15 (API 21–35) &bull; Software Libre (GPLv3) &bull; Sin cuentas, sin nube, sin rastreo
</p>

</div>

<div class="neo-trust-bar">
  <div class="neo-trust-item">
    <strong>Motor oficial Syncthing v2</strong>
    Binario Go sin modificar ejecutándose como servicio en primer plano.
  </div>
  <div class="neo-trust-item">
    <strong>100% Local y P2P</strong>
    Tus archivos nunca pasan por servidores de terceros. Cero telemetría.
  </div>
  <div class="neo-trust-item">
    <strong>Seguridad local reforzada</strong>
    API restringida a loopback con credenciales aleatorias y cifrado TLS.
  </div>
  <div class="neo-trust-item">
    <strong>Soporte universal</strong>
    Binarios 64-bit y 32-bit listos para páginas de 16 KB en Android 15.
  </div>
</div>

## Míralo en acción

<div class="neo-strip" markdown>
<div class="neo-shot" markdown>
![Inicio](../assets/screenshots/home.png)

Velocidad en vivo, progreso global y pausa rápida
</div>
<div class="neo-shot" markdown>
![Carpetas](../assets/screenshots/folders.png)

Estado por carpeta, conflictos y papelera `.stversions`
</div>
<div class="neo-shot" markdown>
![Dispositivos](../assets/screenshots/devices.png)

Emparejamiento por QR y conexiones activas
</div>
<div class="neo-shot" markdown>
![Actividad](../assets/screenshots/activity.png)

Registro de transferencias en tiempo real con filtros
</div>
</div>

## Pensado para velocidad y control diario

<div class="grid cards" markdown>

-   :material-palette-outline:{ .lg .middle } **Material You y AMOLED puro**

    ---

    Interfaz nativa en Jetpack Compose con color dinámico, tema Claro, Oscuro y negro OLED para ahorrar batería.

-   :material-battery-charging-high:{ .lg .middle } **Reglas de red y batería**

    ---

    Sincroniza solo con Wi-Fi/Ethernet y/o mientras carga, con perfiles de rendimiento configurables.

-   :material-folder-lock:{ .lg .middle } **Control total de archivos**

    ---

    Acceso directo al sistema de archivos, editor `.stignore`, gestor de conflictos y restauración de versiones.

-   :material-qrcode-scan:{ .lg .middle } **Emparejamiento inmediato**

    ---

    Conecta con tu PC o NAS en segundos mediante código QR, enlaces profundos o descubrimiento local.

-   :material-shield-lock:{ .lg .middle } **Seguridad por diseño**

    ---

    API key por variable de entorno (nunca en CLI), contraseña Web UI generada al arrancar y `allowBackup="false"`.

-   :material-cellphone-link:{ .lg .middle } **Android antiguos y nuevos**

    ---

    Compatible desde Android 5.0 Lollipop (`minSdk 21`) hasta Android 15 (`targetSdk 35`) en 4 arquitecturas.

</div>

## ¿Por qué NeoSyncthing?

| Aspecto | NeoSyncthing | Clientes Android legados | Nube tradicional (Drive / Dropbox) |
| :--- | :--- | :--- | :--- |
| **Interfaz** | Jetpack Compose nativo + Material 3 / AMOLED | Vistas XML antiguas / WebView | Propietaria con suscripciones |
| **Motor de sincronización** | Syncthing v2 mantenido (listo para Android 15) | Forks abandonados o desactualizados | Servidores cerrados |
| **Privacidad y espacio** | P2P ilimitado, cero nube, cero telemetría | P2P según el fork | Límites de espacio y pagos mensuales |
| **Control de batería y red** | Reglas Wi-Fi / carga y perfiles integrados | Básico o manual | Control limitado en segundo plano |
| **Rango de Android** | Android 5.0 (`API 21`) – Android 15 (`API 35`) | A menudo roto en Android 14+ | Deja fuera versiones antiguas |

## Cómo instalar en 3 pasos

1. **Descarga el APK** desde [GitHub Releases](https://github.com/zer0sh/neosyncthing/releases/latest) (elige `fdroidRelease` o `playRelease`; ambos incluyen las 4 ABIs).
2. **Permite la instalación** desde tu navegador cuando Android lo solicite.
3. **Concede acceso a almacenamiento y notificaciones**, y escanea el QR de tu PC para empezar a sincronizar.

<div class="neo-cta-row" markdown>
[:material-download: Descargar NeoSyncthing APK](https://github.com/zer0sh/neosyncthing/releases/latest){ .md-button .md-button--primary }
[:material-book-open-variant: Documentación técnica](../OVERVIEW.md){ .md-button }
</div>
