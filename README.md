# Bus Stops for TPL FVG

App Android (Kotlin + Jetpack Compose, minSdk 26 / Android 8).

## Ricompilare
    JAVA_HOME=~/.local/android-build/jdk ./gradlew assembleRelease

L'APK finisce in `app/build/outputs/apk/release/app-release.apk`.

## Struttura
- `data/StopsUpdater.kt` – port dello script bash: If-None-Match/ETag, estrae solo stops.txt dallo zip in streaming
- `data/Stops.kt` – parser CSV (gestisce i nomi tra virgolette), distanza
- `AppViewModel.kt` – preferiti, ricerca, fermate vicine, controllo giornaliero
- `ui/` – schermate, toolbar flottante, WebView realtime
- `assets/stops.txt` – copia iniziale, così l'app funziona subito anche offline
