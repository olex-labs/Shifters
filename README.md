# Turni

App Android per pianificare i propri turni di lavoro.

## Funzioni

- **Tipi di turno**: nome, sigla, colore, orario, pausa; i giorni liberi non contano nelle ore.
- **Calendario mensile** (settimana da lunedì), si cambia mese con le frecce o scorrendo.
- **Assegnazione veloce**: scegli un turno sotto il calendario e tocca i giorni.
- **Note** sul singolo giorno (tocca un giorno senza turno selezionato).
- **Rotazioni**: sequenze che si ripetono, applicabili da una data per settimane, mesi o cicli.
- **Totali del mese**: ore lavorate, giorni lavorati, conteggio per tipo.
- **Backup** in un file JSON (esporta/importa).
- **Condivisione** del mese con la famiglia: immagine, testo o file calendario `.ics`.
- **Widget** per la schermata home con oggi e i prossimi giorni.
- **Promemoria** prima dell'inizio del turno (15 min … la sera prima).
- **Straordinario** per giorno, sommato alle ore del mese.
- **Google Calendar**: copia automatica dei turni in un calendario del telefono (es. un calendario Google condiviso con la famiglia).

Tutti i dati restano sul telefono (database Room locale).

## Tecnologie

Kotlin, Jetpack Compose (Material 3), Room, kotlinx.serialization. Android 8.0+ (minSdk 26).

## Build

Apri la cartella con Android Studio, oppure:

```
./gradlew assembleDebug
```

L'APK di debug finisce in `app/build/outputs/apk/debug/app-debug.apk`.
Ogni push su GitHub compila l'app e allega l'APK come artifact della run "Build".

Test della logica (orari, rotazioni, totali): `./gradlew testDebugUnitTest`.
