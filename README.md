# Volumi

App Android per impostare tutti i volumi del telefono con un tocco, scegliendo tra due profili: **Normale** e **Silenzioso**.

## Installazione

**[Scarica Volumi.apk](https://github.com/Baseolo/Volume/raw/main/Volumi.apk)** (versione 1.3, Android 10 o successivo)

Apri il file dal telefono e, se richiesto, consenti l'installazione da questa origine.

## Funzioni

- Ogni profilo ha i propri livelli per musica, chiamate, sveglie, sistema, notifiche e suoneria, oltre alla vibrazione.
- La home mostra i valori reali del telefono; trascina verso il basso per aggiornarli.
- Il bordo del pulsante indica quanto i valori attuali corrispondono al profilo: verde entro il 10%, giallo entro il 25%. Se nessun profilo rientra nel 25%, entrambi i bordi sono rossi.
- Un'icona nella barra di stato segnala il silenzioso.
- In background l'app non esegue nulla e non usa Internet.

## Limiti noti

- Android non permette di azzerare il volume delle chiamate e, su alcuni telefoni, quello delle sveglie.
- Da Android 13 la vibrazione insieme alla suoneria si regola dalle impostazioni del telefono.
- L'icona del silenzioso si aggiorna solo quando l'app è aperta.

## Permessi

| Permesso | A cosa serve |
|---|---|
| Notifiche | Mostrare l'icona del silenzioso |
| Accesso a «Non disturbare» | Entrare e uscire dal muto totale, senza vibrazione |
| Modifica impostazioni di sistema | Regolare la vibrazione con la suoneria, dove possibile |

## Compilazione

Servono JDK 17 o successivo e Android SDK 36.

```
./gradlew testDebugUnitTest assembleDebug
```

## Licenza

[MIT](LICENSE). Se usi questo progetto, mi fa piacere se citi l'autore con un link a questo repository.
