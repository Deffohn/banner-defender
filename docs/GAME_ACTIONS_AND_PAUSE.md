# Player game actions & match pause

This document replaces the ad‑hoc reconnect flags in [RESILIENCE.md](RESILIENCE.md) with a single model: **register now, apply when the player is on the server**.

## Problem

Today the domain emits `SideEffect` (e.g. `Teleport`) and the Paper layer applies them immediately. If `Bukkit.getPlayer` is missing, the effect is **lost** — there is no durable record that the player still owes a teleport, game mode change, or inventory clear.

Special cases patch this gap:

- `respawnAtTeamSpawnOnReconnect` (boolean on `Participant`)
- STARTING staggered attacker TPs only for **online** players in the tick queue (`pendingAttackerPlacements`)

We want one mechanism for every **per‑player** outcome that must survive disconnect, crash, or restart.

## Core idea: `PlayerGameAction` (domain)

Use a **sealed interface** (not a deep class hierarchy) — same style as `SideEffect`:

```java
public sealed interface PlayerGameAction permits
        PlayerGameAction.Teleport,
        PlayerGameAction.SetGameMode,
        PlayerGameAction.ClearInventory,
        PlayerGameAction.ShowMessage {
    record Teleport(LocationPos location) implements PlayerGameAction {}
    record SetGameMode(SideEffect.GameMode mode) implements PlayerGameAction {}
    record ClearInventory() implements PlayerGameAction {}
    record ShowMessage(String messageKey, List<Object> args) implements PlayerGameAction {}
}
```

| Concept | Responsibility |
|--------|----------------|
| **`PlayerGameAction`** | Durable intent for **one player**; serializable in `match-state.yml` |
| **`SideEffect`** | Ephemeral “apply on the server **this tick**” message to the adapter |
| **Registration** | Always append to the player’s pending queue when the match decides the action is required |
| **Application** | Adapter executes; on success, remove from queue (or never enqueue if applied immediately) |

### Scheduling API (on `Match`)

```text
schedulePlayerAction(PlayerId, PlayerGameAction, Change change)
```

1. Resolve `Participant` (must exist for match seats).
2. **If `participant.online()`**  
   - Push `PlayerGameAction` → corresponding `SideEffect`(s) on `change` (apply now).  
   - Do **not** keep a pending copy (register + apply in one step).
3. **If offline**  
   - Append to `participant.pendingActions()` only (register).  
   - No `SideEffect` for that player this tick.

On **`connect(playerId)`** (after seat / team logic):

```text
drainPendingActions(playerId) → SideEffects
```

Replay pending actions in FIFO order, then clear the queue.

### What gets migrated first

| Current behavior | Becomes |
|------------------|---------|
| `teleportToTeamSpawn` / defender temp death lobby TP | `PlayerGameAction.Teleport` |
| `SetGameMode` on connect / death / STARTING | `PlayerGameAction.SetGameMode` |
| `ClearInventory` at STARTING | `PlayerGameAction.ClearInventory` |
| `respawnAtTeamSpawnOnReconnect` | **Removed** — replaced by a queued `Teleport` at `recoverFromServerRestart()` |
| STARTING attacker placement tick | Enqueue `Teleport` per attacker; online ones flush immediately when dequeued in same tick |

Global effects (`Broadcast`, `DayTime`, `AnnounceVictory`, scoreboard) stay **`SideEffect` only** — not player‑queued.

### Persistence (`match-state.yml`)

Per participant (in addition to team / alive / no‑ghost):

```yaml
participants:
  - id: ...
    team: DEFENDERS
    alive: true
    pending-actions:
      - type: teleport
        world: world
        x: 20.5
        ...
      - type: game-mode
        mode: ADVENTURE
```

`InGamePersistedState` holds match‑level `paused` (see below). Only **INGAME** snapshots are written; LOBBY / STARTING / ENDING are not persisted.

### Adapter (`PaperEffectExecutor`)

No separate “action executor” class. The domain class `PlayerGameActions` maps each `PlayerGameAction` to the existing `SideEffect` records; `PaperEffectExecutor` is unchanged.

### Ordering & idempotency

- FIFO per player.  
- Duplicate teleports are allowed (e.g. death then reconnect).  
- Future: `sequence` or `issuedAtEpochMillis` if we need to drop stale actions.

## Match pause

Staff and **automatic pause after server restart** while an INGAME snapshot exists.

### Semantics

| Flag | Meaning |
|------|---------|
| `matchPaused == true` | Match clock **does not** advance; combatants **cannot move** (same hook as STARTING freeze). |
| After restore from disk | Always set `matchPaused = true` in `recoverFromServerRestart()` so everyone can reconnect before the round continues. |
| `/bd pause` / `/bd unpause` | Admin; only while `STARTING` or `INGAME`. Persisted when INGAME. |

On **connect** while paused:

- Run normal reconnect / pending‑action flush (teleport to correct spawn when actions say so).  
- Movement remains locked until `/bd unpause`.  
- Optional message: `player-match-paused`.

Paused match:

- `tick()` returns empty (no phase timers).  
- PvP / damage rules unchanged unless we later add explicit “pause = no damage” (not in v1).

### Relation to game actions

Pause does **not** clear pending queues. Unpause only resumes the clock and movement; pending TPs are applied on connect, not on unpause.

## Implementation phases

1. **Pause** — `matchPaused`, YAML, commands, movement freeze, auto‑pause on recover. **Done.**  
2. **`PlayerGameAction` + queue + YAML** — types, `PlayerGameActionSerde`, `pending-actions` in `match-state.yml`. **Done.**  
3. **Migrate call sites** — `schedulePlayerAction` / `PlayerGameActions` → existing `SideEffect`s; `respawnAtTeamSpawnOnReconnect` removed. **Done.**  
4. **STARTING offline attackers** — staggered placements enqueued for all alive attackers (apply on connect). STARTING disk persistence still out of scope. **Done (in-memory).**  
5. **PLAYTEST** — restart + pending TP, offline softcore respawn, pause/unpause with queued actions.

## Hexagonal boundaries

- **Domain**: `PlayerGameAction`, queues, pause, scheduling, persistence records.  
- **Application**: `PauseMatch`, `UnpauseMatch`, connect/disconnect use cases call `drainPendingActions`.  
- **Adapter**: action applier, movement listener uses `match.matchPaused()`.