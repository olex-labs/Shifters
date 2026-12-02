# Turni

App Android per pianificare i propri turni di lavoro.

## Funzioni (v0.1)

- **Tipi di turno**: nome, sigla, colore, orario, pausa; i giorni liberi non contano nelle ore.
- **Calendario mensile** (settimana da lunedì), si cambia mese con le frecce o scorrendo.
- **Assegnazione veloce**: scegli un turno sotto il calendario e tocca i giorni.
- **Note** sul singolo giorno (tocca un giorno senza turno selezionato).
- **Rotazioni**: sequenze che si ripetono, applicabili da una data per settimane, mesi o cicli.
- **Totali del mese**: ore lavorate, giorni lavorati, conteggio per tipo.
- **Backup** in un file JSON (esporta/importa).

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
