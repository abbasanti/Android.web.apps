# WebApp Launcher (Contenedor Android con Accesos Directos)

Esta aplicación Android permite ingresar cualquier enlace web y nombre, descargar automáticamente el ícono (favicon) del sitio y crear un **acceso directo fijado** en la pantalla de inicio del teléfono o tablet que se abre en pantalla completa usando `WebView` como una ventana independiente en la multitarea de Android.

## Cómo compilar el APK

### Opción A: Usando GitHub Actions (sin instalar nada)
1. Sube este proyecto a un repositorio en GitHub (rama `main` o `master`).
2. Ve a la pestaña **Actions** y espera a que termine el workflow **Build WebApp Launcher APK** (o ejecútalo con **Run workflow**).
3. Descarga el artefacto **`WebApp-Launcher-debug`** e instala el `.apk` en tu Android.

### Opción B: Con Android Studio
1. Abre esta carpeta en Android Studio.
2. Espera a que sincronice Gradle y presiona **Run** o **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
