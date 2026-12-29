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
- `ui/SearchScreen.kt`, `ui/MapScreen.kt` – schede Cerca e Mappa, con i filtri di `ui/SearchFilters.kt`
- `ui/StopsMap.kt`, `ui/StopClusters.kt` – mappa OpenStreetMap (osmdroid) con le fermate raggruppate
- `ui/PullToRefresh.kt` – trascinamento per aggiornare in Vicine e nella pagina della fermata
- `ui/Share.kt` – condivisione delle fermate come testo
- `ui/BackPreview.kt` – gesto indietro predittivo
- `ui/Blur.kt` – sfocatura dietro la toolbar (Haze, da Android 12L)
- `ui/` – schermate, toolbar flottante, WebView realtime
- `assets/stops.txt`, `assets/network.txt` – copia iniziale di fermate e linee, così l'app funziona subito anche offline

## Pubblicare una versione
1. Aggiorna `versionCode` e `versionName` in `app/build.gradle.kts`.
2. Aggiungi la sezione `## <versione> - <data>` in `CHANGELOG.md`: diventa il testo della release su GitHub.
3. Aggiorna i testi del banner in `WhatsNew.kt`.
4. Fai il push del tag `v<versione>`: GitHub Actions esegue i test, compila l'APK e pubblica la release.

## Licenza
Copyright © 2026 EMs1-Dev

Fermate FVG è software libero: puoi usarlo, modificarlo e ridistribuirlo secondo i termini della [GNU General Public License, versione 3](LICENSE). Chi ne distribuisce una versione modificata deve pubblicarne il codice con la stessa licenza. Il programma è fornito senza alcuna garanzia.

La licenza riguarda il codice dell'app, non i dati e i componenti di terzi:
- fermate e linee (`app/src/main/assets`): BusOne e fonti originali TPL FVG, NAP/CCISS, © OpenStreetMap contributors (ODbL 1.0), con i [termini di BusOne](https://proxy.busone.app/#data-terms);
- mappa: © OpenStreetMap contributors;
- loghi di APT Gorizia, Arriva Udine, ATAP Pordenone e Trieste Trasporti (`app/src/main/res/drawable-nodpi/logo_*`): marchi dei rispettivi titolari, usati solo per indicare chi gestisce le linee;
- librerie: AndroidX e Jetpack Compose, Material Icons, ZXing Android Embedded, osmdroid, Reorderable e Haze, tutte con licenza Apache 2.0.

App non ufficiale, non collegata a TPL FVG né alle aziende di trasporto.
