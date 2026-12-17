# Banner Defender

Paper 26.3 plugin implementing the Sky Defender minigame with hexagonal architecture.

## Modules

- `domain` — pure game rules (no Bukkit/Paper)
- `application` — use cases
- `adapter-paper` — Paper listeners, commands, config
- `bootstrap` — shaded plugin jar

## Build

```bash
JAVA_HOME=~/.local/jdk-21.0.8+9 ./gradlew :bootstrap:build
```

Plugin jar: `bootstrap/build/libs/banner-defender-1.0.0-SNAPSHOT.jar`

## Iterate (code → server)

After each plugin change, run this loop before playtesting:

1. `JAVA_HOME=~/.local/jdk-21.0.8+9 ./gradlew test`
2. `JAVA_HOME=~/.local/jdk-21.0.8+9 ./gradlew :bootstrap:build`
3. Copy the jar to the drop folder used for the test server (WSL: `cp bootstrap/build/libs/banner-defender-1.0.0-SNAPSHOT.jar /mnt/d/Downloads/`)
4. Replace the jar on the Paper server, **restart** the server (not `/reload`), then follow [PLAYTEST.md](PLAYTEST.md)

## Requirements

- JDK 25+
- Paper 26.3 server

## Commands

- `/bd join defenders|attackers <player>` (OP, lobby only) and `/bd leave` (lobby only)
- `/bd set lobby|defenders|attackers|banner` (op) — `attackers` adds a list spawn (when `arena.attackers.mode: list` in config)
- `/bd start` and `/bd stop` (op)
- `/bd forcewin defenders` or `/bd forcewin attackers <player>` (op, active match; attacker name must be on attackers team)
- `/bd status` and `/bd status mapsettings`
- `/bd pause` and `/bd unpause` (active match; auto-pause after INGAME restore from disk)

**Main phases:** `LOBBY` → `STARTING` → `INGAME` → `ENDINGGAME`.

**Game phases** (while `INGAME`): `LANDING` → `PREPARATION` → `ASSAULT`.

- `starting-countdown-seconds` — main `STARTING` (adventure)
- `preparation-delay-seconds` (default 45) — duration of game `LANDING` (PvP off)
- `assault-delay-seconds` — during `PREPARATION`, countdown until `ASSAULT` (PvP on; banner still protected until assault)
- `defender-hardcore` (default true) — frozen at `/bd start`; **true** = defender deaths **eliminate** and TP lobby; **false** = temporary adventure cooldown at lobby, then survival (still on team)

Victory rules (natural + forced): **[docs/VICTORY_CONDITIONS.md](docs/VICTORY_CONDITIONS.md)**.

Local checklists: **PLAYTEST.md** (2 clients) and **PLAYTEST-BETA.md** (3+ clients / persistence) — both gitignored.

The **attacker** who hand-breaks the banner in ASSAULT wins. Defenders win when the timer expires (if enabled) or when every attacker is eliminated. All defenders eliminated does **not** auto-win attackers. Late joins stay spectators.

**Resilience:** disconnect marks players offline (no instant elimination in-game); reconnect restores alive combatants. Match progress is saved to `plugins/BannerDefender/match-state.yml` on shutdown and restored on startup. See [docs/RESILIENCE.md](docs/RESILIENCE.md).

## Playtest

See **[PLAYTEST.md](PLAYTEST.md)** for the checklist. Quick setup: set arena spawns and banner, assign teams with `/bd join`, `/bd start`, then exercise assault / resilience scenarios.
