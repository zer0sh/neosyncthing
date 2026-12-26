# NeoSyncthing

> [🇺🇸 English](../index.md) | 🇪🇸 **Español**

![Banner de NeoSyncthing](../assets/screenshots/Banner.jpeg)

**NeoSyncthing** es un cliente nativo y ligero de **Syncthing** para Android construido con **Jetpack Compose** y **Material Design 3 (Material You)**, impulsado por el núcleo oficial de Syncthing en Go (`libsyncthingnative.so`).

---

## Qué hace

- **Sincronización P2P directa**: Sincroniza carpetas de forma continua entre tu móvil o tablet Android, PC, NAS o servidor, sin depender de nubes ni servidores intermediarios.
- **Motor oficial Syncthing v2**: Ejecuta el binario nativo en Go dentro de un `ForegroundService` (`dataSync`) en loopback (`127.0.0.1`), comunicándose por API REST con escrituras atómicas (`PATCH`) y eventos en tiempo real.
- **Interfaz Material 3 moderna**: Soporte para Material You (color dinámico), temas Claro, Oscuro y AMOLED puro, tarjeta de estado global (*Hero Card*) y bitácora de actividad en vivo con filtros.
- **Reglas de red y batería**: Permite sincronizar solo con Wi-Fi/Ethernet y/o mientras el dispositivo está cargando, además de perfiles de rendimiento configurables.
- **Control total de archivos y conflictos**: Sincronización directa en rutas POSIX (`MANAGE_EXTERNAL_STORAGE`), emparejamiento por QR, gestión de conflictos, papelera `.stversions` y editor `.stignore`.
- **Seguridad local reforzada**: `STGUIAPIKEY` inyectada por variable de entorno, credenciales de Web UI generadas automáticamente al arranque y tráfico HTTP restringido exclusivamente a loopback.
- **Amplia compatibilidad**: Funciona desde **Android 5.0 (`minSdk 21`)** hasta **Android 15 (`targetSdk 35`)** en `arm64-v8a`, `armeabi-v7a`, `x86_64` y `x86` con alineación de 16 KB.

---

## Enlaces rápidos

- [Galería de capturas](../GALLERY.md)
- [Documentación técnica](../README.md)
- [Arquitectura](../ARCHITECTURE.md)
- [Compilación y Release](../BUILD_AND_RELEASE.md)
- [Seguridad](../SECURITY.md)
- [Repositorio en GitHub](https://github.com/zer0sh/neosyncthing)
