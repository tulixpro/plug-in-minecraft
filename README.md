# TulixCore

Minecraft Java Paper plugin: economy and server administration foundation.

## Build

- Minecraft/Paper target: **26.3** (stable Paper release line at project start)
- Java toolchain: **25**
- Build with: `./gradlew build` (after adding the Gradle wrapper) or `gradle build`
- Output: `build/libs/TulixCore-1.0.0.jar`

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
- `/tadmin broadcast <Nachricht>`
- `/tadmin clearchat`

## Planned next modules

- 3D vehicle system with a vehicle shop, ownership, and driving controls
- Admin GUI, moderation history, reports, staff chat, warnings, mute and temporary bans
- Configurable economy shop and administrative balance controls

## Aternos note

Aternos only permits installing plugins available in its supported plugin catalogue; it does not provide general upload access for arbitrary custom plugin JARs. This source project can be built for a host that allows custom Paper plugins. Check Aternos' current plugin catalogue before planning to run it there.

## Safety and permissions

Admin functions are permission-gated. Give `tulixcore.admin` only to trusted staff. This project intentionally does not include weapons or weapon-like attack tools.
