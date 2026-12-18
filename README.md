<div align="center">

<img src="docs/icon.png" width="112" alt="Icona di Turni" />

# Turni

**Un'app Android per pianificare i turni di lavoro e condividerli con la famiglia.**

[![Build](https://github.com/olex-labs/Shifters/actions/workflows/build.yml/badge.svg)](https://github.com/olex-labs/Shifters/actions/workflows/build.yml)
[![Versione](https://img.shields.io/badge/versione-0.2.0-00696B)](CHANGELOG.md)
[![Scarica](https://img.shields.io/badge/scarica-turni.apk-00696B?logo=android&logoColor=white)](https://github.com/olex-labs/Shifters/releases/latest/download/turni.apk)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white)

[Scarica](#scarica) · [Funzioni](#funzioni) · [Famiglia](#condividere-con-la-famiglia) · [Compilare](#compilare-dal-codice) · [Privacy](#privacy) · [Contribuire](CONTRIBUTING.md) · [English](README.en.md)

</div>

---

Turni è un calendario fatto per chi lavora a turni. Definisci i tuoi turni una volta, li assegni ai giorni con un tocco o con una rotazione che si ripete da sola, e l'app tiene il conto delle ore. Funziona senza account e senza internet: i dati restano sul telefono, ed escono solo quando decidi tu di condividerli.

<p align="center">
  <img src="docs/screenshots/1-calendario.png" width="24%" alt="Calendario" />
  <img src="docs/screenshots/4-tipi-di-turno.png" width="24%" alt="Tipi di turno" />
  <img src="docs/screenshots/5-rotazioni.png" width="24%" alt="Rotazioni" />
  <img src="docs/screenshots/2-condividi.png" width="24%" alt="Condividi" />
</p>
<p align="center">
  <img src="docs/screenshots/3-immagine-condivisa.png" width="36%" alt="Il mese condiviso come immagine" />
  &nbsp;
  <img src="docs/screenshots/7-widget.png" width="48%" alt="Widget per la schermata home" />
</p>

## Funzioni

**Calendario**
- Il mese intero, con la sigla e il colore del turno su ogni giorno. La settimana parte da lunedì e i weekend sono evidenziati.
- In alto il turno di oggi e di domani, sempre a portata d'occhio.
- Assegnazione veloce: scegli un turno sotto il calendario e tocca i giorni uno dopo l'altro.
- Una nota su qualsiasi giorno, per un cambio turno o un appuntamento.

**Turni e rotazioni**
- Ogni turno ha nome, sigla, colore, orario e pausa. All'inizio ci sono Mattina, Pomeriggio, Notte e Riposo, da adattare.
- Una rotazione è un ciclo che si ripete, per esempio `M M P P N N R R`. La applichi da una data per settimane, mesi o cicli.

**Ore**
- Totale delle ore e dei giorni lavorati nel mese, e quanti turni di ogni tipo.
- Lo straordinario di ogni giorno (per esempio `1:30`) si somma al totale.
- I turni di notte che passano la mezzanotte sono calcolati giusti.

**Famiglia**
- Condividi il mese come immagine colorata, come testo o come file calendario `.ics`.
- Oppure copia i turni in un calendario Google condiviso: chi lo segue li vede sempre aggiornati.

**Promemoria e widget**
- Una notifica prima di ogni turno: 15 minuti, mezz'ora, un'ora, due ore o la sera prima.
- Un widget per la schermata home con oggi e i prossimi giorni.

**Isola attorno alla fotocamera**
- Una pillola nera sopra tutte le app con la sigla del turno: conto alla rovescia nelle 3 ore prima, tempo rimanente durante il turno.
- Quando il turno inizia e quando finisce si allarga con un avviso e una vibrazione.
- Toccala per i dettagli, scorri in su per nasconderla. Si attiva da **Altro** (Accessibilità) e non legge lo schermo.

**Backup**
- Esporta tutto in un file e reimportalo, per esempio su un telefono nuovo.

## Scarica

Dal telefono apri **[turni.apk](https://github.com/olex-labs/Shifters/releases/latest/download/turni.apk)**, poi apri il file scaricato. Android può chiederti di consentire l'installazione dal browser. Il link porta sempre all'ultima versione; le precedenti sono nelle [Release](https://github.com/olex-labs/Shifters/releases).

Per aggiornare ripeti gli stessi passi: la versione nuova si installa sopra la vecchia e i tuoi turni restano.

| Requisito | |
|---|---|
| Android | 8.0 (API 26) o più recente |
| Permessi | Notifiche e sveglie, per i promemoria. Calendario, solo se attivi la copia su Google Calendar. |
| Dimensione | Circa 12 MB |

## Condividere con la famiglia

**Una volta**: nel calendario tocca l'icona di condivisione e scegli **Immagine**, **Testo** o **File calendario (.ics)**. Il file `.ics` si apre in Google Calendar, nel calendario dell'iPhone e in Outlook.

**Sempre aggiornati**, con Google Calendar:
1. Su [calendar.google.com](https://calendar.google.com) crea un calendario chiamato *Turni* (Altri calendari → **+** → Crea nuovo calendario).
2. Nelle sue impostazioni scegli **Condividi con persone specifiche** e aggiungi i familiari.
3. Nell'app vai su **Altro → Google Calendar → Scegli calendario** e scegli *Turni*.

Da quel momento i turni, da un mese fa a un anno avanti, vengono copiati in quel calendario e si aggiornano a ogni modifica. Con **Smetti di copiare** li togli.

## Compilare dal codice

Servono JDK 17 o più recente e l'Android SDK. Il modo più semplice per averli è una versione recente di Android Studio.

```bash
git clone https://github.com/olex-labs/Shifters.git
cd Shifters
./gradlew assembleDebug                     # app/build/outputs/apk/debug/
./gradlew testDebugUnitTest                 # test della logica, sulla JVM
./gradlew testDebugUnitTest -Pscreenshots   # schermate in app/build/screens/
```

Ogni push compila l'app e lancia i test. Ogni push su `main` pubblica `turni.apk` in una nuova Release. L'APK è firmato con una chiave di prova fissa (`app/debug.keystore`), così ogni versione si installa sopra la precedente.

## Come funziona

| Parte | Cosa fa |
|---|---|
| `domain` | Logica pura e testata: ore dei turni (anche a cavallo della mezzanotte), rotazioni, totali, file `.ics`, prossimo promemoria, differenze col calendario. |
| `data` | Database Room (tipi di turno, giorni, rotazioni) e backup JSON. Ogni modifica avvisa widget, promemoria e calendario. |
| `ui` | Jetpack Compose e Material 3: calendario, turni, rotazioni, impostazioni. |
| `share` | Disegna il mese come immagine e prepara il testo e il file `.ics` da condividere. |
| `widget` | Widget Glance che si adatta all'altezza disponibile. |
| `reminders` | Un solo allarme alla volta, per il prossimo turno, rimesso dopo il riavvio e il cambio d'ora. |
| `gcal` | Scrive i turni nel calendario del telefono scelto e tocca solo i giorni cambiati. |

Scritta in Kotlin con Jetpack Compose, Room, Glance e kotlinx.serialization.

## Privacy

Turni non ha account, statistiche d'uso o report automatici. I tuoi turni restano sul telefono.

I dati escono dal telefono solo in due casi, entrambi decisi da te: quando condividi un mese, e quando attivi la copia su Google Calendar. In quel caso i turni vengono scritti nel calendario che hai scelto e Android li sincronizza con il tuo account Google.

## Roadmap

- [ ] Ferie e permessi, con il loro conteggio
- [ ] Esportazione del mese in PDF o CSV
- [ ] Più dimensioni per il widget

Idee e problemi si segnalano nelle [Issue](https://github.com/olex-labs/Shifters/issues). Le novità di ogni versione sono nel [CHANGELOG](CHANGELOG.md).

## Contribuire

Leggi [CONTRIBUTING.md](CONTRIBUTING.md). Partecipando accetti il [Codice di comportamento](CODE_OF_CONDUCT.md). Per un problema di sicurezza leggi [SECURITY.md](SECURITY.md).
