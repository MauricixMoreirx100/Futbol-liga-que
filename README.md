# Fútbol Bolivia — App Android Nativa (Kotlin + Jetpack Compose)

Proyecto Android nativo listo para compilar tu `.apk` directamente en GitHub Actions sin instalar Android Studio.

## Qué incluye
- **Interfaz Android nativa** (Jetpack Compose) con estética neo-brutalista: **Hoy**, **Semana** (con cuadrito especial de **Mañana** y el resto ordenado cronológicamente), **Resultados** y sección **Copas** (Libertadores, Sudamericana y Champions).
- **Menú lateral** con **Tabla** desplegable y selector de **Equipo favorito**.
- **Widget real de pantalla de inicio** (`MatchesWidgetProvider`): muestra los 3 próximos partidos de hoy y reemplaza el primero por tu equipo favorito si juega ese día.
- **Notificación diaria a la 1:00 PM** (`DailyMatchNotificationWorker`): resumen minimalista en viñetas con los partidos de hoy.
- **Workflow de GitHub Actions** (`.github/workflows/build-apk.yml`): compila automáticamente `app-debug.apk`.

## Cómo obtener tu `.apk`
1. Sube todo el contenido de este ZIP a la rama `main` de tu repositorio en GitHub.
2. Ve a la pestaña **Actions** de tu repositorio y abre el workflow **Build Android APK** (se ejecuta solo al subir).
3. Al terminar, descarga el artefacto **FutbolBolivia-APK**, descomprímelo e instala `app-debug.apk` en tu celular Android.
