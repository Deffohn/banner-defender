# Disconnect, offline, restart, and pause

See **[GAME_ACTIONS_AND_PAUSE.md](GAME_ACTIONS_AND_PAUSE.md)** for the full model.

## Player game actions

Per-player teleports, game modes, inventory clears, and messages go through `Match.schedulePlayerAction`:

- **Online:** converted to `SideEffect` immediately via `PlayerGameActions` (same path `PaperEffectExecutor` already uses).
- **Offline:** appended to the participant’s pending queue; flushed on reconnect (`drainPendingActions`).

Pending queues are persisted in `match-state.yml` under `pending-actions` while INGAME.

## Behavior summary

| Situation | Behavior |
|-----------|----------|
| Quit during **LOBBY** | Mark offline, unassign team; scoreboard updates |
| Quit during **STARTING** / **INGAME** | Mark offline; slot stays alive |
| Reconnect combatant | Drain pending actions, restore game mode; STARTING also schedules team spawn |
| **Defender temp death** | Lobby TP + adventure; cooldown is **epoch-based** (keeps running while offline); on expiry, defender spawn + survival queued even if offline |
| **Server restart** with `match-state.yml` | Restore INGAME, queue team-spawn TPs for alive combatants, **auto-pause** |
| **`/bd pause` / `/bd unpause`** | Freeze movement + match clocks (cooldown expiry also waits until unpaused) |
| **`/bd stop`** | Clears saved state |

## Not in scope yet

- Grace timers / forfeit when entire team offline
- Persisting STARTING phase to disk

## Tests

- **Domain**: `MatchTest` (pending actions, offline defender cooldown, recover + reconnect)
- **Application**: `MatchStateTest` / YAML round-trip