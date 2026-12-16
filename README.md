# TulixCore

Minecraft Java Paper plugin: economy and server administration foundation.

## Build

- Minecraft/Paper target: **26.4**
- Java toolchain: **25**
- Build with: `./gradlew build` (after adding the Gradle wrapper) or `gradle build`
- Output: `build/libs/TulixCore-1.2.0.jar`

## Commands

### Economy
- `/money [Spieler]` — show balance
- `/pay <Spieler> <Betrag>` — transfer coins
- `/baltop` — top balances

New accounts start with 100 Coins. Balances are stored in `plugins/TulixCore/economy.yml`.

### Admin (permission: `tulixcore.admin`, default: OP)
- `/tadmin heal [Spieler]`
- `/tadmin feed [Spieler]`
- `/tadmin fly [Spieler]`
- `/tadmin vanish [Spieler]`
- `/tadmin freeze <Spieler>`
- `/tadmin invsee <Spieler>`
- `/tadmin endersee <Spieler>`
- `/tadmin tp <Spieler>`
- `/tadmin speed <Spieler> <1-10>`
- `/tadmin gm <Spieler> <survival|creative|adventure|spectator>`
- `/tadmin nightvision [Spieler]` – Nachtsicht umschalten
- `/tadmin repair` – repariert den Gegenstand in deiner Hand
- `/tadmin hat` – Gegenstand aus der Hand als Helm tragen
- `/tadmin workbench` – öffnet eine Werkbank
- `/tadmin broadcast <Nachricht>`
- `/tadmin clearchat`

### TulixPhone
- `/phone` — gibt dir das TulixPhone.
- Rechtsklick öffnet das Menü mit Kontostand, Spielerliste und Serverinfos.
- Beim Öffnen gibt es einen kurzen Partikel- und Soundeffekt.

## Planned next modules

- 3D vehicle system with a vehicle shop, ownership, and driving controls
- Admin GUI, moderation history, reports, staff chat, warnings, mute and temporary bans
- Configurable economy shop and administrative balance controls

## Aternos note

Aternos only permits installing plugins available in its supported plugin catalogue; it does not provide general upload access for arbitrary custom plugin JARs. This source project can be built for a host that allows custom Paper plugins. Check Aternos' current plugin catalogue before planning to run it there.

## Safety and permissions

Admin functions are permission-gated. Give `tulixcore.admin` only to trusted staff. This project intentionally does not include weapons or weapon-like attack tools.


## Animierte Admin-Flügel

Admins mit der Berechtigung `tulixcore.admin` können die kosmetischen 3D-Flügel umschalten:

- `/tadmin wings` – Flügel für dich selbst aktivieren/deaktivieren.
- `/tadmin wings <Spieler>` – Flügel für einen anderen Spieler umschalten.

Die Flügel bestehen aus animierten Display-Blöcken und Partikeleffekten. Sie verursachen keinen Schaden und geben keine zusätzlichen Flugrechte. Das Feature benötigt keine Client-Mods oder ein separates Dashboard.

## Automatischer Build

GitHub Actions baut das Plugin bei Änderungen. Den JAR-Build findest du im Repository unter **Actions → Build TulixCore → Artifacts**. Bei einem Git-Tag wie `v1.0.1` wird außerdem ein GitHub Release mit der JAR-Datei erstellt.

Hinweis: Der Code ist noch nicht auf einem echten Paper-Server getestet. Erst den Build-Status prüfen und danach auf einem Testserver ausprobieren.
