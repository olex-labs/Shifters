# Contribuire a Turni

Grazie dell'aiuto! Segnalazioni, idee e codice sono tutti benvenuti.

## Segnalare un problema

Apri una [issue](https://github.com/olex-labs/Shifters/issues/new/choose) con il modello "Problema" e scrivi:
- modello del telefono e versione di Android;
- versione di Turni;
- cosa hai fatto, cosa ti aspettavi e cosa è successo.

## Proporre un'idea

Apri una issue con il modello "Idea" e racconta cosa vuoi fare, non solo come. Turni vuole restare semplice e veloce.

## Lavorare sul codice

1. Crea un ramo da `main`, per esempio `fix/widget-colori`.
2. Compila e lancia i test:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```
3. Aggiungi un test per ogni comportamento che cambi. La logica sta in `domain/` e si testa sulla JVM, senza telefono.
4. Per le modifiche alla grafica aggiorna le schermate con `./gradlew testDebugUnitTest -Pscreenshots` e copia quelle cambiate in `docs/screenshots/`.
5. Apri una pull request compilando il modello.

### Stile

- Kotlin con lo stile ufficiale, file piccoli con un compito chiaro.
- Le schermate usano Jetpack Compose e Material 3; i colori stanno in `ui/theme`.
- I testi dell'app sono in italiano.

### Struttura

```
app/src/main/java/com/turni/app/
  domain/      logica pura: orari, rotazioni, totali, .ics, promemoria
  data/        database Room, repository, backup
  ui/          schermate Compose e tema
  share/       immagine, testo e .ics da condividere
  widget/      widget Glance
  reminders/   notifiche prima del turno
  gcal/        copia nel calendario del telefono
docs/          icona e schermate per il README
```
