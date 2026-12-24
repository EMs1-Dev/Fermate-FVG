# Fermate FVG

App Android (Kotlin + Jetpack Compose, minSdk 26 / Android 8).

## Ricompilare
    JAVA_HOME=~/.local/android-build/jdk ./gradlew assembleRelease

L'APK finisce in `app/build/outputs/apk/release/app-release.apk`.

## Struttura
- `data/StopsUpdater.kt` – scarica il GTFS solo se è cambiato (If-None-Match/ETag) e lo legge in streaming
- `data/Network.kt` – ricava dal GTFS le linee di ogni fermata, con gestore, tipo e mezzo
- `data/Stops.kt` – parser CSV (gestisce i nomi tra virgolette), distanza
- `AppViewModel.kt` – preferiti, ricerca, fermate vicine, controllo giornaliero
- `ui/AppLayout.kt` – un pannello sui telefoni, due sugli schermi grandi
- `ui/StopsMap.kt`, `ui/StopClusters.kt` – mappa OpenStreetMap (osmdroid) con le fermate raggruppate
- `ui/` – schermate, toolbar flottante, WebView realtime
- `assets/stops.txt`, `assets/network.txt` – copia iniziale di fermate e linee, così l'app funziona subito anche offline

## Pubblicare una versione
1. Aggiorna `versionCode` e `versionName` in `app/build.gradle.kts`.
2. Aggiungi la sezione `## <versione> - <data>` in `CHANGELOG.md`: diventa il testo della release su GitHub.
3. Aggiorna i testi del banner in `WhatsNew.kt`.
4. Fai il push del tag `v<versione>`: GitHub Actions esegue i test, compila l'APK e pubblica la release.
