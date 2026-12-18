# Changelog

Le novità di ogni versione di Turni.
Il formato segue [Keep a Changelog](https://keepachangelog.com/it-IT/1.1.0/).

## [Non ancora rilasciato]

### Aggiunto
- Isola attorno alla fotocamera, presa come spunto da AI Locale: una pillola nera sopra tutte le app con la sigla del turno e un anello. Prima del turno (fino a 3 ore) mostra il conto alla rovescia, durante il turno il tempo rimanente. Quando il turno inizia e quando finisce si allarga con un avviso e una vibrazione. Toccala per la card con barra e pulsanti, scorri in su per nasconderla fino alla fase successiva. Si attiva da Altro → Isola attorno alla fotocamera (Accessibilità); non legge lo schermo.

### Migliorato
- L'APK ora è la versione ottimizzata (release) invece di quella di debug: l'app si apre e scorre molto più veloce.
- Dopo ogni modifica widget, promemoria e calendario si aggiornano in sottofondo, una volta sola anche se si toccano tanti giorni di fila.

## [0.2.0] - 2026-12-07

### Aggiunto
- Riquadro con il turno di oggi e di domani in cima al calendario.
- Condivisione del mese come immagine, testo o file calendario `.ics`.
- Copia automatica dei turni in un calendario del telefono, per esempio un calendario Google condiviso con la famiglia.
- Widget per la schermata home con oggi e i prossimi giorni.
- Promemoria prima dell'inizio del turno, da 15 minuti alla sera prima.
- Straordinario per giorno, sommato al totale del mese.

### Cambiato
- Grafica rifinita: intestazione del mese con ore e giorni, weekend evidenziati, nuovi colori.
- La scheda "Backup" diventa "Altro" e raccoglie anche promemoria e Google Calendar.
- `turni.apk` si scarica da un link fisso e si installa sopra la versione precedente.

## [0.1.0] - 2026-12-02

Prima versione.

### Aggiunto
- Tipi di turno con nome, sigla, colore, orario e pausa.
- Calendario mensile con assegnazione veloce e note.
- Rotazioni che si ripetono.
- Totale delle ore del mese.
- Backup in un file JSON.
