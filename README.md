# FirmTrack Pro — Android Firmware Tracker (Jetpack Compose + AGSL GPU Shaders)

Aplicación Android nativa inspirada en el flujo visual de monitoreo de actualizaciones Samsung (teléfonos, plegables, relojes, auriculares y tablets), construida con el stack más moderno de diseño y gráficos en Android.

## Motor Gráfico y Diseño UI

- **Jetpack Compose + Material 3 (BOM 2024.12.01)** con Edge-to-Edge nativo y temas dinámicos (`Light`, `Dark Emerald`, `Pure OLED`, `Material You`).
- **AGSL `RuntimeShader` (Vulkan/Skia GPU Pipeline en Android 13+)**:
  - `AURORA_MESH_AGSL`: fondo fluido esmeralda animado en tiempo real directamente en GPU (con fallback Canvas de 60–120 FPS para Android 8–12).
  - `HOLO_SHIMMER_AGSL`: barrido holográfico animado sobre las tarjetas que detectan un nuevo firmware OTA.
- **Shared Element Transitions (`SharedTransitionLayout`)**: transición continua donde la tarjeta del dispositivo se transforma en la cabecera de `Device Details`.
- **Física de Resortes (`Spring.DampingRatioMediumBouncy`)**: compresión táctil en tarjetas, menús modales fluidos, entradas escalonadas (`StaggeredSlideIn`) y explosión de partículas (`OtaCelebrationParticles`) al detectar una nueva actualización.
- **Dock Flotante Glassmórfico**: barra inferior translúcida en cápsula con botón central de escaneo Radar animado y retroalimentación háptica.
- **Renderizado Procedural 2.5D en Canvas**: iconos vectoriales dinámicos con brillo metálico para S Ultra, Z Fold, Buds Pro, Watch y Tablet.

## Funcionalidades Reales Incluidas

1. **Cliente FOTA Samsung Real (`SamsungFotaClient.kt`)**: consulta el servidor XML oficial `https://fota-cloud-dn.ospserver.net/firmware/{CSC}/{MODEL}/version.xml`, clasifica actualizaciones **Major One UI** (badge dorado ★) frente a **Security Updates** (badge verde azulado) e infiere la fecha del parche de seguridad.
2. **Escaneo Automático en Segundo Plano (`AutoScanWorker.kt`)**: tareas periódicas con `WorkManager` configurables de 10 min a 3 horas.
3. **Alertas OTA Instantáneas (`NotificationHelper.kt`)**: notificaciones de alta prioridad estilo pantalla de bloqueo con soporte para permisos de Android 13+.
4. **Persistencia Local + Backup/Restore JSON**: basado en `DataStore Preferences` sin dependencias frágiles de KSP.
5. **Simulador Integrado**: desde *Settings → App & Data* puedes disparar una captura OTA simulada (Major One UI) o una notificación de prueba al instante.

## Compilar el APK automáticamente con GitHub Actions (sin PC)

1. Crea un repositorio nuevo en GitHub y sube todo el contenido de este ZIP (manteniendo la carpeta oculta `.github/workflows/build-apk.yml`).
2. Ve a la pestaña **Actions** en GitHub.
3. El workflow **Build FirmTrack Pro APK** compilará el proyecto automáticamente con JDK 17 + Gradle 8.10.2 + Android SDK 35.
4. Al terminar, descarga el artefacto **`FirmTrackPro-Debug-APK`** e instala `app-debug.apk` en tu dispositivo.
