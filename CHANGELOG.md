# Changelog

Le novità di ogni versione di Fermate FVG. La sezione della versione pubblicata diventa il testo della release su GitHub.

## 1.9 - 2026-12-31

### Novità
- Due widget per aprire le fermate preferite dalla schermata Home. "Fermate" mostra icona e nome, e solo l'icona quando è stretto; "Solo icone" non mostra mai i nomi. Si ridimensionano liberamente e più sono grandi più fermate mostrano.
- Le fermate di un widget e il loro ordine si scelgono quando lo si aggiunge e si cambiano quando si vuole, dalle sue impostazioni (tenendolo premuto) o dalle Impostazioni dell'app.
- Tenendo premuta l'icona dell'app compaiono Preferiti, Vicine, Cerca e Mappa, nell'ordine scelto per la barra.
- L'animazione dell'autobus sostituisce la rotellina e la barra di avanzamento in tutti i caricamenti, anche usando i pulsanti per aggiornare.
- Icona dell'app ritoccata.

## 1.8 - 2026-12-30

### Novità
- Nella pagina di una fermata si aggiornano gli orari trascinando verso il basso, come in Vicine.
- Condivisione delle fermate come testo, una per riga con nome e link agli orari, leggibile anche da chi non ha l'app: dai Preferiti, scegliendole tutte o solo alcune, oppure dalla pagina di una fermata senza doverla salvare.
- Le schede nella barra si possono riordinare dalle Impostazioni. La prima resta la schermata iniziale e l'ultima le Impostazioni.
- Anche la Mappa si può scegliere come schermata iniziale.
- "Segnala un bug" in Impostazioni → Informazioni apre le segnalazioni su GitHub.

## 1.7 - 2026-12-25

### Novità
- La mappa ha una scheda tutta sua: Cerca resta per l'elenco, Mappa mostra tutte le fermate con più spazio, senza la barra di ricerca ma con i filtri per linea, gestore, tipo e mezzo.
- I filtri di Cerca e Mappa sono indipendenti: ognuna ricorda i suoi.
- Sugli schermi stretti la barra in basso si compatta per far posto alla quinta scheda.

## 1.6 - 2026-12-25

### Novità
- Negli elenchi di Preferiti, Vicine e Cerca il pulsante accanto al cuore mostra la fermata sulla mappa dell'app. Il pulsante per aprire il navigatore del telefono resta nel riquadro della mappa e nella pagina della fermata.
- Gesto indietro predittivo: trascinando dal bordo si vede in anteprima la schermata precedente. Le anteprime si vedono da Android 15, o da Android 14 attivandole nelle opzioni sviluppatore.
- Il gesto indietro chiude la mappa e torna all'elenco o alla scheda da cui si era aperta.

### Problemi risolti
- Passando dalla mappa all'elenco della ricerca, o uscendo dalla personalizzazione dei preferiti, l'elenco resta al punto in cui era.

## 1.5 - 2026-12-25

### Novità
- I loghi dei gestori nei sottomenu del filtro delle linee.

### Problemi risolti
- In Vicine il trascinamento verso il basso ora aggiorna la posizione: da Android 12 l'effetto elastico dell'elenco lo bloccava.
- La finestra per scegliere la linea ha una dimensione fissa e non si ingrandisce più di scatto aprendo e chiudendo i sottomenu.

## 1.4 - 2026-12-24

### Novità
- Filtro delle linee più ordinato: sotto la ricerca ci sono "Tutte le linee" e un sottomenu per ogni gestore (APT Gorizia, Arriva Udine, ATAP Pordenone, Trieste Trasporti). La linea 2 e la 1M hanno accanto l'icona del tram e del battello.
- In Vicine si aggiorna la posizione trascinando l'elenco verso il basso: un autobus percorre la sua linea fino al capolinea.
- Il contenuto sfuma dietro la barra in basso, che ora ha un effetto vetro. La sfocatura richiede Android 12L o successivo; sulle versioni precedenti resta la sfumatura.
- L'app è software libero con licenza GNU GPL 3.0.

### Problemi risolti
- Dopo un aggiornamento della posizione, Vicine resta in cima sulla fermata più vicina.
- Vicine avvisa se la nuova posizione non arriva, invece di lasciare in silenzio quella vecchia.

## 1.3 - 2026-12-24

### Novità
- Mappa delle fermate (OpenStreetMap) nella scheda Cerca: toccando una fermata compaiono nome, distanza, linee e gli stessi pulsanti dell'elenco.
- Filtri nella ricerca: linea, gestore (Trieste Trasporti, APT Gorizia, Arriva Udine, ATAP Pordenone), urbane o extraurbane, autobus, tram o battello. Valgono anche sulla mappa.
- Preferiti personalizzabili con la matita in alto a destra: ordine delle fermate, nome e icona, a scelta tra 32.
- Distanza anche nei preferiti e nella ricerca. Nei preferiti si può togliere dalle Impostazioni.
- Icona del tram per le fermate della tramvia di Opicina e del battello per la linea Trieste–Muggia.

## 1.2 - 2026-12-24

### Novità
- Accanto al codice di ogni fermata compaiono, in ordine crescente, le linee che ci passano. Nella pagina della fermata c'è l'elenco completo.
- Schermata iniziale a scelta tra Preferiti e Vicine: l'app la chiede al primo avvio e si cambia dalle Impostazioni. È anche la prima nella barra in basso.
- Su tablet e pieghevoli aperti la fermata si apre nella metà destra dello schermo, mentre a sinistra si continua a usare l'elenco.
- Banner di benvenuto alla prima apertura dopo l'installazione.

### Problemi risolti
- Con il telefono in orizzontale i contenuti non finiscono più sotto la fotocamera o i tasti di sistema.

## 1.1 - 2026-12-24

### Novità
- L'app ora si chiama Fermate FVG.
- Scansione del QR sul foglio degli orari dalla barra di ricerca.
- Pulsante accanto al cuore per raggiungere la fermata con l'app di mappe predefinita.
- Banner con le novità al primo avvio dopo un aggiornamento.

### Problemi risolti
- La ricerca trova anche i codici con lettere, come 30I02.
- Tornando da una fermata, la ricerca e la posizione nella lista restano come le avevi lasciate.
- Vicine si aggiorna da sola dopo aver dato il permesso dalle impostazioni di sistema.
- All'avvio non compare più per un attimo "Nessuna fermata salvata".

## 1.0 - 2026-12-23

Prima versione, con il nome Bus Stops for TPL FVG.

- Fermate preferite, vicine con il GPS e ricerca per nome o codice.
- Orari in tempo reale di ogni fermata dentro l'app.
- Elenco delle fermate aggiornato automaticamente, al massimo una volta al giorno.
