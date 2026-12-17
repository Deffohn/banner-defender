# Victory conditions

Natural endings happen during **STARTING** or **INGAME** (`MainPhase`). `/bd stop` is not a victory; it resets to lobby with `FORCE_STOPPED` messaging.

## Natural wins (gameplay)

| Outcome | Winner | When | Notes |
|--------|--------|------|--------|
| **Banner destroyed** | One **attacker** (the breaker) | `GamePhase.ASSAULT` only | Attacker must **hand-break** the banner block. Support cannot be broken in ASSAULT. Explosions never remove the banner. Per-attacker title/chat (`VictoryMessage`); not a shared “team” attacker win. |
| **All attackers eliminated** | **Defenders** (team) | `LANDING`, `PREPARATION`, or `ASSAULT` | Every attacker seat is dead (`alive == false`). If all attackers are offline but still “alive”, the match **does not** end. |
| **Time expired** | **Defenders** or **none** | `INGAME` while `max-duration-seconds` > 0 | If `defenders-win-on-timeout: true` (default), defenders win. If false, match ends with no winner. |

### What does **not** end the match

- **All defenders eliminated** (hardcore: lobby + eliminated). Attackers must still break the banner (or wait for timer). No automatic attacker team win.
- **All defenders on softcore cooldown** — they remain on the team (not eliminated).
- Banner or support removed by **explosion**, piston, or any non–hand-break path — blocks are protected; no “unknown breaker” victory.

## Forced endings (OP / staff)

Requires an active match (`STARTING` or `INGAME`). Permission: `bannerdefender.admin`.

| Command | Result | Validation |
|---------|--------|------------|
| `/bd forcewin defenders` | Defenders win, `WinReason.FORCED_VICTORY` | None beyond active match. |
| `/bd forcewin attackers <player>` | Named attacker wins (individual victory messaging) | `<player>` must be **online**, seated on the match, and on **attackers**. Defenders, spectators, and players not in the match are rejected. |
| `/bd stop` | Lobby reset | `WinReason.FORCE_STOPPED` — not a competitive victory. |

There is **no** `/bd forcewin attackers` without a player name. Attacker forced wins are always attributed to one breaker, same style as banner wins.

## Config frozen at `/bd start`

These affect wins but are snapshotted into `match-state.yml` for restored INGAME matches:

- `defender-hardcore` — whether defender deaths eliminate (hardcore) or temp lobby cooldown (softcore).
- `defenders-win-on-timeout`
- `max-duration-seconds`
- Preparation / assault delays (phase gates for banner and PvP)

## Messaging reference

| `WinReason` | Typical audience message keys |
|-------------|-------------------------------|
| `BANNER_DESTROYED` | `victory-title-attacker-solo`, `victory-chat-attacker-banner` (+ breaker name) |
| `ALL_ATTACKERS_DEAD` | `victory-title-defenders-survived`, `victory-chat-all-attackers-dead` |
| `TIME_EXPIRED` | Defender hold or neutral titles per `defenders-win-on-timeout` |
| `FORCED_VICTORY` | Defender team or `victory-chat-attacker-forced` for named attacker |
| `FORCE_STOPPED` | `victory-title-stopped` (admin stop) |

Player-facing strings live in `config.yml` → `messages.*`; the domain uses `VictoryMessages` keys, not raw enum names.