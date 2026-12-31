<div align="center">

<img src="docs/icon.png" alt="Icona di Fermate FVG" width="128">

# Fermate FVG

**Gli orari in tempo reale delle fermate TPL FVG, a portata di mano.**

[<img src="https://raw.githubusercontent.com/machiav3lli/oandbackupx/034b226cea5c1b30eb4f6a6f313e4dadcbb0ece4/badge_github.png" alt="Scarica da GitHub" height="80">](https://github.com/EMs1-Dev/Fermate-FVG/releases/latest)
[<img src="https://raw.githubusercontent.com/ImranR98/Obtainium/main/assets/graphics/badge_obtainium.png" alt="Installa con Obtainium" height="80">](https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/EMs1-Dev/Fermate-FVG)

[![Versione](https://img.shields.io/github/v/release/EMs1-Dev/Fermate-FVG?label=versione&color=00788b)](https://github.com/EMs1-Dev/Fermate-FVG/releases/latest)
[![Download](https://img.shields.io/github/downloads/EMs1-Dev/Fermate-FVG/total?label=download&color=00788b)](https://github.com/EMs1-Dev/Fermate-FVG/releases)
[![Android 8+](https://img.shields.io/badge/Android-8%2B-00788b)](#installare)
[![Licenza GPL 3.0](https://img.shields.io/github/license/EMs1-Dev/Fermate-FVG?label=licenza&color=00788b)](LICENSE)

</div>

Fermate FVG è un'app Android per chi si muove con i mezzi pubblici in Friuli Venezia Giulia. Trovi la fermata tra quelle salvate, intorno a te, per nome o sulla mappa, e con un tocco vedi i prossimi passaggi su [realtime.tplfvg.it](https://realtime.tplfvg.it). È gratuita, senza pubblicità e a codice aperto.

App non ufficiale, non collegata a TPL FVG né alle aziende di trasporto.

## Cosa fa
- **Preferiti** con nome, icona e ordine a scelta, e la distanza da te
- **Vicine**: le fermate intorno a te, dalla più vicina
- **Cerca** per nome, codice o con il QR del foglio degli orari, con filtri per linea, gestore, tipo e mezzo
- **Mappa** di tutte le fermate della regione, con gli stessi filtri
- **Widget** per aprire le fermate preferite dalla schermata Home, con il nome o solo con le icone
- Condivisione delle fermate come testo, leggibile anche da chi non ha l'app
- Elenco di fermate e linee incluso nell'app e aggiornato da solo quando cambia
- Tema chiaro e scuro, tablet e pieghevoli, lettura dello schermo

## Installare
Scarica l'APK dall'[ultima release](https://github.com/EMs1-Dev/Fermate-FVG/releases/latest) e aprilo sul telefono: Android chiede di consentire l'installazione da questa origine. Con [Obtainium](https://obtainium.imranr.dev) ricevi anche gli aggiornamenti.

Gli aggiornamenti si installano sopra la versione precedente senza perdere preferiti e impostazioni.

Hai trovato un problema? [Segnalalo qui](https://github.com/EMs1-Dev/Fermate-FVG/issues).

## Ricompilare
Kotlin e Jetpack Compose. Servono un JDK 17 e l'SDK di Android.

    ./gradlew assembleRelease

L'APK finisce in `app/build/outputs/apk/release/app-release.apk`.

## Struttura
In `app/src/main/java/app/busstops/fvg`; l'icona originale è `docs/icon.svg`.
- `data/StopsUpdater.kt` – scarica il GTFS solo se è cambiato (If-None-Match/ETag) e lo legge in streaming
- `data/Network.kt` – ricava dal GTFS le linee di ogni fermata, con gestore, tipo e mezzo
- `data/Stops.kt` – parser CSV (gestisce i nomi tra virgolette), distanza
- `AppViewModel.kt` – preferiti, ricerca, fermate vicine, controllo giornaliero
- `ui/AppLayout.kt` – un pannello sui telefoni, due sugli schermi grandi
- `ui/SearchScreen.kt`, `ui/MapScreen.kt` – schede Cerca e Mappa, con i filtri di `ui/SearchFilters.kt`
- `ui/StopsMap.kt`, `ui/StopClusters.kt` – mappa OpenStreetMap (osmdroid) con le fermate raggruppate
- `ui/PullToRefresh.kt` – trascinamento per aggiornare in Vicine e nella pagina della fermata
- `ui/BusLoading.kt` – animazione di caricamento usata in tutta l'app
- `ui/Share.kt` – condivisione delle fermate come testo
- `ui/BackPreview.kt` – gesto indietro predittivo
- `ui/Blur.kt` – sfocatura dietro la toolbar (Haze, da Android 12L)
- `widget/` – widget della schermata Home: disposizione in base alla dimensione (`WidgetGrid.kt`), disegno (`StopWidgets.kt`), scelta delle fermate (`WidgetSettingsActivity.kt`)
- `Shortcuts.kt`, `LaunchTarget.kt` – scorciatoie dell'icona e apertura diretta di una scheda o di una fermata
- `ui/` – schermate, toolbar flottante, WebView realtime
- `app/src/main/assets/` (`stops.txt`, `network.txt`) – copia iniziale di fermate e linee, così l'app funziona subito anche offline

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
