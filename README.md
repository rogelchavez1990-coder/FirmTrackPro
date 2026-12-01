# FirmTrack Pro v3 — Samsung Firmware Tracker + Official Model Icons + Hardware Pulse

## Correcciones y Mejoras Clave en v3

1. **Detección FOTA Real sin Falsos Positivos (`SamsungFotaClient.kt` + `AutoScanWorker.kt`)**:
   - Al agregar o editar un dispositivo, su estado inicial es **`Pending`** (sin inventar compilaciones falsas ni heredar compilaciones viejas al cambiar de modelo).
   - El primer escaneo verifica la compilación real en `https://fota-cloud-dn.ospserver.net/firmware/{CSC}/{MODEL}/version.xml` y la guarda como **línea base verificada (`Up to date`)**. Solo se marca **`New Update`** cuando Samsung publica una compilación posterior (o si en tu teléfono actual el servidor FOTA tiene una compilación estrictamente más nueva que tu PDA instalado).
   - Reporta errores HTTP (403/404) si la combinación Modelo/CSC no existe en el servidor FOTA y extrae el historial real de `<value>`.
2. **Versiones Reales de Android y One UI (Sin One UI 9.1)**:
   - Parsea el atributo oficial `o="..."` dentro de `<latest o="16">` y mapea exclusivamente versiones reales existentes (One UI 6.1, 7.0, 8.0, 8.5, 9.0).
3. **Detección Exacta de Modelo, CSC, Software y Hardware (`DeviceInspector.kt`)**:
   - Lectura dual (`android.os.SystemProperties` + `/system/bin/getprop`) para modelo exacto, código CSC activo (`ro.csc.sales_code`, `ro.boot.carrierid`, `ril.sales_code`, `persist.omc.sales_code`, `omc_etcpath`), versión real de One UI (`ro.build.version.oneui` y `Build.VERSION.SEM_PLATFORM_INT`), SoC, CPU, RAM, almacenamiento, resolución/Hz y batería.
   - Nueva tarjeta **`THIS DEVICE`** directamente en la página principal (`HomeScreen.kt`).
4. **Catálogo Oficial de Iconos Samsung (`SamsungModelCatalog.kt` + `DeviceIllustrations.kt`)**:
   - 11 diseños oficiales diferenciados y más de 45 modelos mapeados automáticamente (S Ultra Titanium 5 lentes, A36/A56 con isla vertical negra + Key Island, A34/A54 anillos flotantes, F07/M doble cámara, Z Fold, Z Flip Flex Window, Tab S Ultra, Watch Ultra botón naranja, Buds 3/4 Pro con Blade Lights) + selector visual al crear/editar.
5. **Eliminación Real y Limpia de Dispositivos (`DevicesScreen.kt` + `FirmwareRepository.kt`)**:
   - Inicia limpio detectando solo tu dispositivo actual (sin ejemplos fijos).
   - Botón directo de **eliminar** en cada fila de `Devices`, botón **Delete All** en la cabecera y botón de borrado dentro del editor y detalles.
