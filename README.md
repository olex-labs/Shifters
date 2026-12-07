<p align="center">
  <img src="docs/banner.svg" alt="Turni" width="100%">
</p>

<p align="center">
  <b>App Android per pianificare i turni di lavoro e condividerli con la famiglia.</b><br>
  Semplice, colorata, tutta in italiano. Funziona anche senza internet.
</p>

<p align="center">
  <a href="https://github.com/olex-labs/Shifters/releases/latest/download/turni.apk"><img src="https://img.shields.io/badge/Scarica-turni.apk-00696B?style=for-the-badge&logo=android&logoColor=white" alt="Scarica turni.apk"></a>
  <a href="https://github.com/olex-labs/Shifters/actions/workflows/build.yml"><img src="https://github.com/olex-labs/Shifters/actions/workflows/build.yml/badge.svg" alt="Build"></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white" alt="Android 8.0+">
</p>

---

## Com'è

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/1-calendario.png" width="240"><br><sub><b>Calendario</b><br>oggi e domani, mese colorato, totali</sub></td>
    <td align="center"><img src="docs/screenshots/4-tipi-di-turno.png" width="240"><br><sub><b>Tipi di turno</b><br>nome, sigla, colore e orario</sub></td>
    <td align="center"><img src="docs/screenshots/5-rotazioni.png" width="240"><br><sub><b>Rotazioni</b><br>cicli che si ripetono da soli</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/2-condividi.png" width="240"><br><sub><b>Condividi</b><br>immagine, testo o calendario</sub></td>
    <td align="center"><img src="docs/screenshots/3-immagine-condivisa.png" width="240"><br><sub><b>Cosa riceve la famiglia</b><br>il mese pronto per WhatsApp</sub></td>
    <td align="center"><img src="docs/screenshots/6-altro.png" width="240"><br><sub><b>Altro</b><br>Google Calendar, promemoria, backup</sub></td>
  </tr>
</table>

<p align="center">
  <img src="docs/screenshots/7-widget.png" width="360"><br>
  <sub><b>Widget</b> per la schermata home: oggi e i prossimi giorni a colpo d'occhio</sub>
</p>

## Cosa sa fare

| | |
|---|---|
| 🗓️ **Calendario del mese** | Ogni giorno con la sigla e il colore del turno. Settimana da lunedì, weekend evidenziati, si scorre tra i mesi. |
| 🖌️ **Assegnazione veloce** | Scegli un turno sotto il calendario e tocca i giorni uno dopo l'altro. |
| 🔁 **Rotazioni** | Crea un ciclo (es. M M P P N N R R) e applicalo per settimane, mesi o cicli. |
| ⏱️ **Ore e straordinari** | Totale ore e giorni lavorati del mese, con lo straordinario di ogni giorno. I turni di notte sono calcolati giusti. |
| 📝 **Note** | Una nota su qualsiasi giorno (cambi turno, appuntamenti…). |
| 👨‍👩‍👧 **Condivisione** | Manda il mese come immagine, testo o file calendario `.ics`. |
| 📅 **Google Calendar** | Copia i turni in un calendario Google condiviso: la famiglia li vede sempre aggiornati. |
| 🔔 **Promemoria** | Notifica da 15 minuti a la sera prima dell'inizio del turno. |
| 📱 **Widget** | Oggi e i prossimi giorni sulla schermata home. |
| 💾 **Backup** | Esporta e importa tutto in un file, per cambiare telefono senza perdere niente. |

## Installare l'app

1. Dal telefono apri **[turni.apk](https://github.com/olex-labs/Shifters/releases/latest/download/turni.apk)** (serve essere entrati in GitHub con un account che ha accesso a questo repository).
2. Apri il file scaricato e, se Android lo chiede, consenti l'installazione da questa fonte.
3. Per aggiornare, ripeti gli stessi passi: la versione nuova si installa sopra la vecchia e **i turni restano**.

Il link scarica sempre l'ultima versione: ogni modifica al codice ne pubblica una nuova nelle [Release](https://github.com/olex-labs/Shifters/releases).

## Condividere i turni con la famiglia

**Una volta, al volo** → nel calendario tocca l'icona <kbd>Condividi</kbd> e scegli:
- **Immagine**: il mese colorato, perfetto per WhatsApp;
- **Testo**: l'elenco giorno per giorno;
- **File calendario (.ics)**: si apre in Google Calendar o nel calendario dell'iPhone.

**Sempre aggiornati, in automatico** → con Google Calendar:
1. Su [calendar.google.com](https://calendar.google.com) crea un calendario chiamato **Turni** (Altri calendari → **+** → Crea nuovo calendario).
2. Nelle impostazioni di quel calendario → **Condividi con persone specifiche** → aggiungi i familiari.
3. Nell'app: **Altro → Google Calendar → Scegli calendario** → scegli **Turni**.

Da quel momento i turni (da un mese fa a un anno avanti) vengono copiati lì e si aggiornano a ogni modifica.

## Primi passi

1. **Turni**: controlla i quattro turni di esempio (Mattina, Pomeriggio, Notte, Riposo) e modificali con i tuoi orari.
2. **Rotazioni**: se lavori a ciclo, crea la sequenza e premi **Applica**.
3. **Calendario**: sistema i giorni diversi con l'assegnazione veloce o toccando il giorno.
4. **Altro**: attiva i promemoria e, se vuoi, Google Calendar.
5. Tieni premuto sulla schermata home → **Widget** → **Turni**.

## Privacy

I dati restano **solo sul telefono**: niente account, niente server. Escono dal telefono solo quando li condividi tu o se attivi la copia su Google Calendar.

---

<details>
<summary><b>Per sviluppatori</b></summary>

**Tecnologie**: Kotlin, Jetpack Compose (Material 3), Room, Glance (widget), kotlinx.serialization. Android 8.0+ (minSdk 26).

```
app/src/main/java/com/turni/app/
├── data/        database Room, repository, backup JSON
├── domain/      logica pura e testata: orari, rotazioni, totali, .ics, promemoria
├── ui/          schermate Compose (calendario, turni, rotazioni, altro)
├── share/       immagine del mese, testo e file .ics
├── widget/      widget Glance
├── reminders/   notifiche prima del turno
└── gcal/        copia dei turni nel calendario del telefono
```

**Build**: apri il progetto con Android Studio, oppure `./gradlew assembleDebug`.

**Test della logica**: `./gradlew testDebugUnitTest`.

**Screenshot**: `./gradlew testDebugUnitTest -Pscreenshots` genera le immagini in `app/build/screens/` (Robolectric + Roborazzi). Su GitHub c'è la workflow "Screenshots" da lanciare a mano.

**CI**: ogni push compila e testa; ogni push su `main` pubblica `turni.apk` in una Release. L'APK è firmato con una chiave di prova fissa (`app/debug.keystore`) così gli aggiornamenti si installano sopra la versione precedente.

</details>
