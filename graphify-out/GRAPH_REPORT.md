# Graph Report - banner-defender  (2026-12-17)

## Corpus Check
- 121 files · ~23,655 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 6 file(s) not represented in the graph (top: (none) 2, .mdc 1, .jar 1)

## Summary
- 1220 nodes · 4179 edges · 65 communities (34 shown, 31 thin omitted)
- Extraction: 80% EXTRACTED · 20% INFERRED · 0% AMBIGUOUS · INFERRED: 828 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Community Hubs (Navigation)
- MatchTest
- PaperEffectExecutor.java
- MatchUseCasesTest
- LocationPos
- Disconnect, offline, restart, and pause
- messages
- arena
- MatchListener.java
- Match
- TeamId
- MatchRepository
- ArenaConfig
- PaperEffectExecutor
- org.bukkit.command.CommandSender
- BannerDefenderCommand.java
- BannerBlocks.java
- BannerDefenderCommand
- PluginConfig
- plugin.yml
- MatchListener.java
- Winner
- .forMainPhase
- PlayerGameAction
- MatchStateYamlMapper
- SideEffect
- Verify this build
- PaperEffectExecutor
- Banner Defender
- BdCommandSupport
- MatchSnapshot
- Player game actions & match pause
- WinReason
- .forOutcome
- ArenaProtectionListener.java
- DomainException
- .of
- fr.deffohn.bannerdefender.domain.model.PlayerId
- .beginInGame
- PlayerGameActionSerde
- DonutAttackerSpawns
- DonutAttackerSpawnsTest
- org.bukkit.configuration.file.FileConfiguration
- MatchStateYamlMapper
- config.yml
- Decision
- GamePhase
- CLAUDE.md
- TeleportLocationRules
- Winner
- Victory conditions
- MainPhase
- defenders
- lobby
- donut
- TimeProvider

## God Nodes (most connected - your core abstractions)
1. `Match` - 183 edges
2. `MatchResult` - 94 edges
3. `MatchRepository` - 92 edges
4. `Change` - 63 edges
5. `ArenaConfig` - 61 edges
6. `messages` - 60 edges
7. `ApplicationServices` - 57 edges
8. `MatchRules` - 45 edges
9. `MatchTest` - 44 edges
10. `MatchUseCasesTest` - 41 edges

## Surprising Connections (you probably didn't know these)
- `Problem` --references--> `SideEffect`  [INFERRED]
  docs/GAME_ACTIONS_AND_PAUSE.md → domain/src/main/java/fr/deffohn/bannerdefender/domain/effect/SideEffect.java
- `Player game actions` --references--> `SideEffect`  [INFERRED]
  docs/RESILIENCE.md → domain/src/main/java/fr/deffohn/bannerdefender/domain/effect/SideEffect.java
- `Victory rules & messaging — **focus**` --references--> `VictoryMessage`  [INFERRED]
  PLAYTEST.md → domain/src/main/java/fr/deffohn/bannerdefender/domain/display/VictoryMessage.java
- `Messaging reference` --references--> `WinReason`  [INFERRED]
  docs/VICTORY_CONDITIONS.md → domain/src/main/java/fr/deffohn/bannerdefender/domain/match/outcome/WinReason.java
- `Core idea: `PlayerGameAction` (domain)` --references--> `SideEffect`  [INFERRED]
  docs/GAME_ACTIONS_AND_PAUSE.md → domain/src/main/java/fr/deffohn/bannerdefender/domain/effect/SideEffect.java

## Import Cycles
- None detected.

## Communities (65 total, 31 thin omitted)

### Community 1 - "PaperEffectExecutor.java"
Cohesion: 0.12
Nodes (4): Locations, DeathDisplayRenderer, PausePresence, PlayerListColors

### Community 2 - "MatchUseCasesTest"
Cohesion: 0.09
Nodes (4): MatchUseCasesTest, MatchRules, InMemoryMatchRepository, DomainBoundariesTest

### Community 3 - "LocationPos"
Cohesion: 0.11
Nodes (6): LocationPos, PlayerId, AttackerSpawnSanitizer, AttackerPlacement, AttackerPlacementState, ListAttackerSpawns

### Community 4 - "Disconnect, offline, restart, and pause"
Cohesion: 0.29
Nodes (5): Behavior summary, Disconnect, offline, restart, and pause, Not in scope yet, Player game actions, Tests

### Community 5 - "messages"
Cohesion: 0.03
Nodes (60): messages, arena-attackers-set, arena-banner-set, arena-defenders-set, arena-lobby-set, banner-assault-locked, banner-attackers-only, banner-pvp-locked (+52 more)

### Community 6 - "arena"
Cohesion: 0.14
Nodes (14): arena, attackers, banner, banner-support, list, mode, world, x (+6 more)

### Community 8 - "Match"
Cohesion: 0.11
Nodes (7): Semantics, BannerBreakResult, MatchPauseVisuals, UpdateScoreboard, Match, Change, MatchResult

### Community 9 - "TeamId"
Cohesion: 0.19
Nodes (4): TeamId, ATTACKERS, DEFENDERS, SPECTATOR

### Community 10 - "MatchRepository"
Cohesion: 0.07
Nodes (22): ApplicationServices, MatchLookup, HandleBannerBreak, HandlePlayerDeath, BootstrapMatch, ForceMatchVictory, PauseMatch, StartMatchCountdown (+14 more)

### Community 12 - "ArenaConfig"
Cohesion: 0.05
Nodes (9): BannerBlocks, BannerPlacement, ArenaConfig, BannerObjective, BlockPos, ArenaConfigTest, BannerObjectiveTest, MatchStateTest (+1 more)

### Community 13 - "PaperEffectExecutor"
Cohesion: 0.17
Nodes (4): BannerDefenderPlugin, DefenderNoGhostListener, MatchTickScheduler, PaperEffectExecutor

### Community 15 - "BannerDefenderCommand.java"
Cohesion: 0.18
Nodes (5): ForceWinBdCommand, JoinLeaveBdCommands, SetArenaBdCommand, StartMatchBdCommand, StatusBdCommand

### Community 18 - "PluginConfig"
Cohesion: 0.07
Nodes (6): PluginConfig, ChatMessageRenderer, NametagTeams, ScoreboardRenderer, VictoryDisplayRenderer, DeathAnnouncement

### Community 19 - "plugin.yml"
Cohesion: 0.10
Nodes (19): api-version, author, default, description, default, description, aliases, description (+11 more)

### Community 23 - "PlayerGameAction"
Cohesion: 0.20
Nodes (13): Adapter (`PaperEffectExecutor`), Core idea: `PlayerGameAction` (domain), Ordering & idempotency, Scheduling API (on `Match`), What gets migrated first, AnnounceVictory, PlayerGameAction, ClearInventory (+5 more)

### Community 24 - "MatchStateYamlMapper"
Cohesion: 0.15
Nodes (5): FileMatchRepository, Persistence (`match-state.yml`), MatchClockState, InGamePersistedState, ParticipantState

### Community 25 - "SideEffect"
Cohesion: 0.13
Nodes (12): SideEffect, Broadcast, ClearInventory, DayTime, GameMode, ADVENTURE, CREATIVE, SPECTATOR (+4 more)

### Community 26 - "Verify this build"
Cohesion: 0.20
Nodes (10): Already verified (skip unless you suspect a regression), Banner Defender — playtest (current build), Commands, banner, arena, Defender death (NoGhostDeath) — **focus**, Lobby, UI, STARTING, Pause & restart, Report template, Ship loop (every iteration) (+2 more)

### Community 28 - "Banner Defender"
Cohesion: 0.29
Nodes (7): Banner Defender, Build, Commands, Iterate (code → server), Modules, Playtest, Requirements

### Community 29 - "BdCommandSupport"
Cohesion: 0.36
Nodes (4): BdCommandSupport, CombatSide, ATTACKERS, DEFENDERS

### Community 31 - "Player game actions & match pause"
Cohesion: 0.33
Nodes (6): Hexagonal boundaries, Implementation phases, Match pause, Player game actions & match pause, Problem, Relation to game actions

### Community 32 - "WinReason"
Cohesion: 0.25
Nodes (7): WinReason, ALL_ATTACKERS_DEAD, BANNER_DESTROYED, FORCE_STOPPED, FORCED_VICTORY, NONE, TIME_EXPIRED

### Community 38 - "fr.deffohn.bannerdefender.domain.model.PlayerId"
Cohesion: 0.14
Nodes (5): DefenderRespawnCountdown, RefreshPlayerList, BannerDestroyed, PlayerEliminated, Participant

### Community 39 - ".beginInGame"
Cohesion: 0.13
Nodes (6): SetPvpEnabled, StartingCountdownTitle, DomainEvent, MatchStarted, PvpUnlocked, MatchClock

### Community 46 - "config.yml"
Cohesion: 0.18
Nodes (10): assault-delay-seconds, defender-hardcore, defender-prevent-respawn-countdown, defenders-win-on-timeout, max-duration-seconds, min-attackers, min-defenders, preparation-delay-seconds (+2 more)

### Community 47 - "Decision"
Cohesion: 0.50
Nodes (4): Decision, DESTROYED, NOT_THE_BANNER, REJECTED

### Community 49 - "GamePhase"
Cohesion: 0.29
Nodes (5): PhaseChanged, GamePhase, ASSAULT, LANDING, PREPARATION

### Community 57 - "TeleportLocationRules"
Cohesion: 0.27
Nodes (5): TeleportLocationRules, TeleportKind, ATTACKER_LIST, DEFENDERS, LOBBY

### Community 58 - "Winner"
Cohesion: 0.25
Nodes (4): Winner, ATTACKERS, DEFENDERS, NONE

### Community 59 - "Victory conditions"
Cohesion: 0.22
Nodes (6): Config frozen at `/bd start`, Forced endings (OP / staff), Messaging reference, Natural wins (gameplay), Victory conditions, What does **not** end the match

### Community 60 - "MainPhase"
Cohesion: 0.25
Nodes (6): DayTimeControl, MainPhase, ENDINGGAME, INGAME, LOBBY, STARTING

### Community 61 - "defenders"
Cohesion: 0.29
Nodes (7): defenders, pitch, world, x, y, yaw, z

### Community 62 - "lobby"
Cohesion: 0.29
Nodes (7): lobby, pitch, world, x, y, yaw, z

### Community 63 - "donut"
Cohesion: 0.29
Nodes (7): donut, center-x, center-z, max-radius, min-radius, surface-y, world

## Knowledge Gaps
- **31 isolated node(s):** `ATTACKER_LIST`, `DEFENDERS`, `LOBBY`, `ATTACKERS`, `DEFENDERS` (+26 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 248 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **31 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `Match` connect `Match` to `MatchTest`, `PaperEffectExecutor.java`, `MatchUseCasesTest`, `MatchListener.java`, `TeamId`, `MatchRepository`, `list`, `ArenaConfig`, `PaperEffectExecutor`, `BannerDefenderCommand.java`, `BannerBlocks.java`, `PluginConfig`, `MatchListener.java`, `Winner`, `MatchStateYamlMapper`, `SideEffect`, `PaperEffectExecutor`, `WinReason`, `ArenaProtectionListener.java`, `.connect`, `.of`, `fr.deffohn.bannerdefender.domain.model.PlayerId`, `.beginInGame`, `fr.deffohn.bannerdefender.domain.model.LocationPos`, `GamePhase`, `Winner`?**
  _High betweenness centrality (0.223) - this node is a cross-community bridge._
- **What connects `ATTACKER_LIST`, `DEFENDERS`, `LOBBY` to the rest of the system?**
  _31 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `PaperEffectExecutor.java` be split into smaller, more focused modules?**
  _Cohesion score 0.1206896551724138 - nodes in this community are weakly interconnected._
- **Why does `MatchRepository` connect `MatchRepository` to `PaperEffectExecutor.java`, `ArenaProtectionListener.java`, `MatchUseCasesTest`, `.of`, `MatchListener.java`, `ArenaConfig`, `PaperEffectExecutor`, `org.bukkit.command.CommandSender`, `PluginConfig`, `MatchListener.java`, `MatchStateYamlMapper`?**
  _High betweenness centrality (0.055) - this node is a cross-community bridge._
- **Should `MatchUseCasesTest` be split into smaller, more focused modules?**
  _Cohesion score 0.08935574229691877 - nodes in this community are weakly interconnected._
- **Why does `MatchResult` connect `Match` to `MatchTest`, `MatchUseCasesTest`, `.connect`, `fr.deffohn.bannerdefender.domain.model.PlayerId`, `.beginInGame`, `TeamId`, `MatchRepository`, `PaperEffectExecutor`, `org.bukkit.command.CommandSender`, `SideEffect`, `Winner`?**
  _High betweenness centrality (0.048) - this node is a cross-community bridge._
- **Should `LocationPos` be split into smaller, more focused modules?**
  _Cohesion score 0.11264367816091954 - nodes in this community are weakly interconnected._