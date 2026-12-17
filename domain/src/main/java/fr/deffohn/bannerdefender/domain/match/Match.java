package fr.deffohn.bannerdefender.domain.match;

import fr.deffohn.bannerdefender.domain.BannerBreakResult;
import fr.deffohn.bannerdefender.domain.MatchResult;
import fr.deffohn.bannerdefender.domain.effect.SideEffect;
import fr.deffohn.bannerdefender.domain.event.DomainEvent;
import fr.deffohn.bannerdefender.domain.exception.DomainException;
import fr.deffohn.bannerdefender.domain.match.arena.ArenaConfig;
import fr.deffohn.bannerdefender.domain.match.arena.BannerObjective;
import fr.deffohn.bannerdefender.domain.match.clock.MatchClock;
import fr.deffohn.bannerdefender.domain.match.clock.MatchClockState;
import fr.deffohn.bannerdefender.domain.match.outcome.WinReason;
import fr.deffohn.bannerdefender.domain.match.outcome.Winner;
import fr.deffohn.bannerdefender.domain.match.phase.GamePhase;
import fr.deffohn.bannerdefender.domain.match.state.InGamePersistedState;
import fr.deffohn.bannerdefender.domain.match.state.MatchSnapshot;
import fr.deffohn.bannerdefender.domain.match.team.Participant;
import fr.deffohn.bannerdefender.domain.match.team.ParticipantState;
import fr.deffohn.bannerdefender.domain.match.team.TeamId;
import fr.deffohn.bannerdefender.domain.model.BlockPos;
import fr.deffohn.bannerdefender.domain.model.LocationPos;
import fr.deffohn.bannerdefender.domain.model.MainPhase;
import fr.deffohn.bannerdefender.domain.model.PlayerId;
import fr.deffohn.bannerdefender.domain.daytime.DayTimeControl;
import fr.deffohn.bannerdefender.domain.port.AttackerSpawnSanitizer;
import fr.deffohn.bannerdefender.domain.spawn.AttackerPlacement;
import fr.deffohn.bannerdefender.domain.spawn.AttackerPlacementState;
import fr.deffohn.bannerdefender.domain.spawn.AttackerSpawnRepartition;
import fr.deffohn.bannerdefender.domain.display.VictoryMessages;
import fr.deffohn.bannerdefender.domain.playeraction.PlayerGameAction;
import fr.deffohn.bannerdefender.domain.playeraction.PlayerGameActions;
import fr.deffohn.bannerdefender.domain.port.TimeProvider;

import java.util.ArrayDeque;
import java.util.Optional;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Single-match aggregate for one Sky Defender arena.
 * Mutations stay here; Minecraft side effects are returned, never executed.
 */
public final class Match {
    private final TimeProvider time;
    private MatchRules rules;
    private ArenaConfig arena;
    private final Map<PlayerId, Participant> participants = new LinkedHashMap<>();
    private final MatchClock clock = new MatchClock();
    private MainPhase mainPhase;
    private GamePhase gamePhase;
    private BannerObjective banner;
    private boolean pvpEnabled;
    private Winner winner;
    private WinReason winReason;
    private PlayerId individualVictor;
    private final Map<PlayerId, LocationPos> attackerSpawnAssignments = new LinkedHashMap<>();
    private final Deque<AttackerPlacement> pendingAttackerPlacements = new ArrayDeque<>();
    private boolean startingCountdownStarted;
    private int startingRosterDefenders;
    private int startingRosterAttackers;
    private boolean matchPaused;

    private Match(MatchRules rules, ArenaConfig arena, TimeProvider time) {
        this.time = Objects.requireNonNull(time, "time");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.arena = arena == null ? ArenaConfig.empty() : arena;
        this.mainPhase = MainPhase.LOBBY;
        this.gamePhase = null;
        this.banner = bannerFromArena(this.arena);
        this.pvpEnabled = false;
        this.winner = Winner.NONE;
        this.winReason = WinReason.NONE;
    }

    public static Match create(MatchRules rules, ArenaConfig arena, TimeProvider time) {
        return new Match(rules, arena, time);
    }

    public MainPhase mainPhase() {
        return mainPhase;
    }

    public GamePhase gamePhase() {
        return gamePhase;
    }

    public boolean pvpEnabled() {
        return pvpEnabled;
    }

    public boolean combatPvpAllowed() {
        return mainPhase == MainPhase.INGAME
                && (gamePhase == GamePhase.PREPARATION || gamePhase == GamePhase.ASSAULT);
    }

    public MatchRules rules() {
        return rules;
    }

    public ArenaConfig arena() {
        return arena;
    }

    public Winner winner() {
        return winner;
    }

    public WinReason winReason() {
        return winReason;
    }

    public PlayerId individualVictor() {
        return individualVictor;
    }

    public boolean matchPaused() {
        return matchPaused;
    }

    public MatchClock clock() {
        return clock;
    }

    public Participant participant(PlayerId playerId) {
        return participants.get(playerId);
    }

    public LocationPos attackerSpawnFor(PlayerId playerId) {
        return attackerSpawnAssignments.get(playerId);
    }

    public MatchSnapshot snapshot() {
        return new MatchSnapshot(
                mainPhase,
                gamePhase,
                clock.startingCountdownRemaining(),
                clock.landingRemaining(),
                clock.assaultCountdownRemaining(),
                clock.elapsedSeconds(),
                rules.maxDurationSeconds(),
                clock.startedAtEpochMillis(),
                pvpEnabled,
                countAlive(TeamId.DEFENDERS),
                countAlive(TeamId.ATTACKERS),
                arena.isReadyToStart(),
                matchPaused,
                winner,
                winReason,
                individualVictor
        );
    }

    public MatchResult opened() {
        Change change = new Change();
        appendDayTimeReconcile(change);
        change.effect(SideEffect.Broadcast.of("match-lobby"));
        change.effect(new SideEffect.RefreshPlayerList());
        return change.build();
    }

    public MatchResult reconcileDayTime() {
        Change change = new Change();
        appendDayTimeReconcile(change);
        return change.buildWithoutScoreboard();
    }

    public boolean shouldInterceptDefenderDeath(PlayerId playerId) {
        if (mainPhase != MainPhase.INGAME || gamePhase == null) {
            return false;
        }
        Participant participant = participants.get(playerId);
        return participant != null
                && participant.alive()
                && participant.team() == TeamId.DEFENDERS;
    }

    private void appendDayTimeReconcile(Change change) {
        arena.lobbySpawn().ifPresent(spawn -> change.effect(
                new SideEffect.DayTime(spawn.world(), DayTimeControl.forMainPhase(mainPhase))
        ));
    }

    public MatchResult joinTeam(PlayerId playerId, TeamId team) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(team, "team");
        if (team == TeamId.SPECTATOR) {
            throw new DomainException("Teams can only be joined as defenders or attackers");
        }
        if (mainPhase != MainPhase.LOBBY) {
            throw new DomainException("Teams can only be changed in the lobby");
        }
        Participant participant = participants.computeIfAbsent(playerId, Participant::new);
        participant.setOnline(true);
        participant.setAlive(true);
        participant.setTeam(team);
        Change change = new Change();
        change.effect(SideEffect.MessagePlayer.of(playerId, "player-joined-team", team));
        change.effect(SideEffect.Broadcast.of("player-joined-team-broadcast", playerId, team));
        return change.build();
    }

    public MatchResult leaveTeam(PlayerId playerId) {
        Objects.requireNonNull(playerId, "playerId");
        if (mainPhase != MainPhase.LOBBY) {
            throw new DomainException("Teams can only be changed in the lobby");
        }
        Participant participant = participants.computeIfAbsent(playerId, Participant::new);
        participant.setOnline(true);
        participant.setAlive(true);
        participant.setTeam(TeamId.SPECTATOR);
        Change change = new Change();
        change.effect(SideEffect.MessagePlayer.of(playerId, "player-left-team"));
        return change.build();
    }

    public MatchResult connect(PlayerId playerId) {
        Objects.requireNonNull(playerId, "playerId");
        Participant existing = participants.get(playerId);
        if (mainPhase == MainPhase.LOBBY) {
            if (existing == null) {
                participants.put(playerId, new Participant(playerId));
            } else {
                existing.setOnline(true);
            }
            Change change = new Change();
            change.effect(new SideEffect.SetGameMode(playerId, SideEffect.GameMode.ADVENTURE));
            teleportLobby(playerId, change);
            change.effect(SideEffect.MessagePlayer.of(playerId, "player-welcome"));
            return change.build();
        }

        Change change = new Change();
        boolean active = mainPhase == MainPhase.STARTING
                || (mainPhase == MainPhase.INGAME && gamePhase != null);
        if (active && existing != null && existing.alive() && existing.team().isCombat()) {
            restoreActiveCombatant(existing, change);
            return change.build();
        } else if (existing == null) {
            Participant spectator = new Participant(playerId);
            spectator.setTeam(TeamId.SPECTATOR);
            spectator.setAlive(false);
            participants.put(playerId, spectator);
        } else {
            existing.setOnline(true);
            if (mainPhase != MainPhase.LOBBY) {
                existing.setAlive(false);
                existing.setTeam(TeamId.SPECTATOR);
            }
        }
        change.effect(new SideEffect.SetGameMode(playerId, SideEffect.GameMode.SPECTATOR));
        teleportLobby(playerId, change);
        change.effect(SideEffect.MessagePlayer.of(playerId, "player-spectating"));
        return change.build();
    }

    public MatchResult disconnect(PlayerId playerId) {
        Objects.requireNonNull(playerId, "playerId");
        Participant participant = participants.get(playerId);
        if (participant == null) {
            return MatchResult.empty();
        }
        participant.setOnline(false);
        if (mainPhase == MainPhase.LOBBY && participant.team().isCombat()) {
            participant.setTeam(TeamId.SPECTATOR);
            Change change = new Change();
            change.effect(new SideEffect.RefreshPlayerList());
            return change.build();
        }
        if (mainPhase == MainPhase.STARTING
                && participant.alive()
                && participant.team().isCombat()
                && shouldAbortStarting()) {
            Change change = new Change();
            abortStarting(change);
            return change.build();
        }
        return MatchResult.empty();
    }

    public void applyLaunchRules(MatchRules launchRules) {
        if (mainPhase != MainPhase.LOBBY) {
            throw new DomainException("Launch settings can only be applied in the lobby");
        }
        this.rules = Objects.requireNonNull(launchRules, "launchRules");
    }

    public MatchResult forceVictory(Winner winner) {
        return forceVictory(winner, Optional.empty());
    }

    public MatchResult forceVictory(Winner winner, Optional<PlayerId> individual) {
        Objects.requireNonNull(winner, "winner");
        Objects.requireNonNull(individual, "individual");
        if (winner == Winner.NONE) {
            throw new DomainException("A winner must be chosen");
        }
        if (winner == Winner.ATTACKERS && individual.isEmpty()) {
            throw new DomainException("Attacker forced victory requires a player");
        }
        if (winner == Winner.ATTACKERS && individual.isPresent()) {
            Participant victor = participants.get(individual.get());
            if (victor == null || victor.team() != TeamId.ATTACKERS) {
                throw new DomainException("Forced attacker victory requires an attacker on this match");
            }
        }
        if (mainPhase != MainPhase.STARTING
                && mainPhase != MainPhase.INGAME) {
            throw new DomainException("Victory can only be forced during an active match");
        }
        Change change = new Change();
        return finish(winner, WinReason.FORCED_VICTORY, individual, change);
    }

    public void markAllOffline() {
        for (Participant participant : participants.values()) {
            participant.setOnline(false);
        }
    }

    public MatchResult recoverFromServerRestart() {
        markAllOffline();
        matchPaused = mainPhase == MainPhase.STARTING || mainPhase == MainPhase.INGAME;
        Change change = new Change();
        for (Participant participant : participants.values()) {
            if (participant.alive() && participant.team().isCombat()) {
                scheduleTeamSpawnTeleport(participant, change);
            }
        }
        change.effect(new SideEffect.UpdateScoreboard(snapshot()));
        if (mainPhase == MainPhase.INGAME) {
            change.effect(SideEffect.Broadcast.of("match-resumed"));
            if (matchPaused) {
                change.effect(SideEffect.Broadcast.of("match-paused"));
            }
        }
        change.effect(new SideEffect.RefreshPlayerList());
        if (matchPaused) {
            change.effect(new SideEffect.MatchPauseVisuals());
        }
        return change.build();
    }

    public MatchResult pauseMatch() {
        ensurePausablePhase();
        if (matchPaused) {
            return MatchResult.empty();
        }
        matchPaused = true;
        Change change = new Change();
        change.effect(SideEffect.Broadcast.of("match-paused"));
        change.effect(new SideEffect.MatchPauseVisuals());
        return change.build();
    }

    public MatchResult unpauseMatch() {
        ensurePausablePhase();
        if (!matchPaused) {
            return MatchResult.empty();
        }
        matchPaused = false;
        Change change = new Change();
        change.effect(SideEffect.Broadcast.of("match-unpaused"));
        change.effect(new SideEffect.MatchPauseVisuals());
        return change.build();
    }

    private void ensurePausablePhase() {
        if (mainPhase != MainPhase.STARTING && mainPhase != MainPhase.INGAME) {
            throw new DomainException("Only an active match can be paused");
        }
    }

    public void applyArenaLayoutFromConfig(ArenaConfig layout) {
        this.arena = Objects.requireNonNull(layout, "layout");
        if (!banner.destroyed()) {
            this.banner = bannerFromArena(this.arena);
        }
    }

    public java.util.Optional<InGamePersistedState> capturePersistedState() {
        if (mainPhase != MainPhase.INGAME || gamePhase == null) {
            return java.util.Optional.empty();
        }
        List<ParticipantState> seats = participants.values().stream()
                .map(ParticipantState::from)
                .toList();
        List<AttackerPlacementState> assignments = attackerSpawnAssignments.entrySet().stream()
                .map(entry -> new AttackerPlacementState(entry.getKey().value(), entry.getValue()))
                .toList();
        return java.util.Optional.of(new InGamePersistedState(
                rules,
                gamePhase,
                MatchClockState.from(clock),
                pvpEnabled,
                matchPaused,
                seats,
                assignments
        ));
    }

    public static Match restoreInGame(InGamePersistedState state, ArenaConfig arenaLayout, TimeProvider time) {
        Objects.requireNonNull(state, "state");
        Match match = new Match(state.rules(), arenaLayout, time);
        match.mainPhase = MainPhase.INGAME;
        match.gamePhase = state.gamePhase();
        state.clock().applyTo(match.clock);
        match.pvpEnabled = state.pvpEnabled();
        match.matchPaused = state.matchPaused();
        match.winner = Winner.NONE;
        match.winReason = WinReason.NONE;
        match.banner = bannerFromArena(arenaLayout);
        match.pendingAttackerPlacements.clear();
        match.startingCountdownStarted = false;
        match.participants.clear();
        for (ParticipantState seat : state.participants()) {
            Participant participant = seat.toParticipant();
            participant.setOnline(false);
            match.participants.put(participant.id(), participant);
        }
        match.attackerSpawnAssignments.clear();
        for (AttackerPlacementState assignment : state.attackerSpawnAssignments()) {
            match.attackerSpawnAssignments.put(
                    PlayerId.of(assignment.playerId()),
                    assignment.location()
            );
        }
        return match;
    }

    public MatchResult startCountdown() {
        return startCountdown(AttackerSpawnSanitizer.IDENTITY);
    }

    public MatchResult startCountdown(AttackerSpawnSanitizer sanitizer) {
        return startCountdown(sanitizer, true);
    }

    public MatchResult startCountdown(AttackerSpawnSanitizer sanitizer, boolean bannerObjectivePresent) {
        Objects.requireNonNull(sanitizer, "sanitizer");
        if (mainPhase != MainPhase.LOBBY) {
            throw new DomainException("Match can only be started from the lobby");
        }
        if (!arena.isReadyToStart()) {
            throw new DomainException("Arena is not ready");
        }
        if (!bannerObjectivePresent) {
            throw new DomainException("Banner and support blocks must exist in the world");
        }
        if (belowMinimum()) {
            throw new DomainException("Not enough players");
        }
        int attackerCount = countOnlineAlive(TeamId.ATTACKERS);
        if (!arena.attackerSpawns().hasEnoughSpawns(attackerCount)) {
            throw new DomainException("Not enough attacker spawn points");
        }
        pvpEnabled = false;
        prepareAttackerPlacements(sanitizer);
        if (rules.startingCountdownSeconds() == 0) {
            return beginInGame();
        }
        Change change = new Change();
        change.enterStarting();
        clearCombatInventories(change);
        startingCountdownStarted = false;
        startingRosterDefenders = countOnlineAlive(TeamId.DEFENDERS);
        startingRosterAttackers = countOnlineAlive(TeamId.ATTACKERS);
        clock.setStartingCountdownRemaining(rules.startingCountdownSeconds());
        setAdventureForOnlineParticipants(change);
        placeDefendersAtSpawns(change, SideEffect.GameMode.ADVENTURE);
        change.effect(new SideEffect.SetPvpEnabled(false));
        if (pendingAttackerPlacements.isEmpty()) {
            armStartingCountdown(change);
        }
        return change.build();
    }

    public MatchResult tick() {
        if (matchPaused && (mainPhase == MainPhase.STARTING || mainPhase == MainPhase.INGAME)) {
            return MatchResult.empty();
        }
        if (mainPhase == MainPhase.STARTING) {
            return tickStarting();
        }
        if (mainPhase != MainPhase.INGAME || gamePhase == null) {
            return MatchResult.empty();
        }
        if (gamePhase == GamePhase.LANDING) {
            return tickLanding();
        }
        if (gamePhase == GamePhase.PREPARATION) {
            return tickPreparation();
        }
        if (gamePhase == GamePhase.ASSAULT) {
            return tickAssault();
        }
        return MatchResult.empty();
    }

    public MatchResult handleDeath(PlayerId playerId) {
        return handleDeath(playerId, java.util.Optional.empty());
    }

    public MatchResult handleDeath(PlayerId playerId, java.util.Optional<PlayerId> killer) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(killer, "killer");
        if (mainPhase != MainPhase.INGAME || gamePhase == null) {
            return MatchResult.empty();
        }
        Participant participant = participants.get(playerId);
        if (participant == null || !participant.alive() || !participant.team().isCombat()) {
            return MatchResult.empty();
        }
        if (participant.team() == TeamId.DEFENDERS) {
            return applyDefenderFatalHit(participant, killer);
        }
        Change change = new Change();
        eliminate(participant, killer, change);
        if (gamePhase == GamePhase.LANDING
                || gamePhase == GamePhase.PREPARATION
                || gamePhase == GamePhase.ASSAULT) {
            Winner wipe = wipedWinner();
            if (wipe != Winner.NONE) {
                return finish(wipe, WinReason.ALL_ATTACKERS_DEAD, Optional.empty(), change);
            }
        }
        return change.build();
    }

    public BannerBreakResult handleBannerBreak(PlayerId playerId, BlockPos broken) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(broken, "broken");
        if (!banner.isBannerBlock(broken)) {
            return BannerBreakResult.ignored();
        }
        Participant participant = participants.get(playerId);
        if (participant == null || !participant.alive() || participant.team() != TeamId.ATTACKERS) {
            return rejected(playerId, "banner-attackers-only");
        }
        if (gamePhase != GamePhase.ASSAULT) {
            return rejected(playerId, "banner-assault-locked");
        }
        banner.markDestroyed();
        Change change = new Change();
        change.event(new DomainEvent.BannerDestroyed(playerId, time.epochMillis()));
        return new BannerBreakResult(
                BannerBreakResult.Decision.DESTROYED,
                finish(Winner.ATTACKERS, WinReason.BANNER_DESTROYED, Optional.of(playerId), change)
        );
    }

    public MatchResult stopAndReset() {
        Change change = new Change();
        if (mainPhase == MainPhase.STARTING || mainPhase == MainPhase.INGAME) {
            change.effect(SideEffect.Broadcast.of("match-stopped"));
            change.effect(new SideEffect.AnnounceVictory(
                    VictoryMessages.forOutcome(Winner.NONE, WinReason.FORCE_STOPPED, Optional.empty())
            ));
        }
        applyReset(rules, arena, change);
        return change.build();
    }

    public MatchResult reset(MatchRules newRules, ArenaConfig newArena) {
        Change change = new Change();
        applyReset(newRules, newArena, change);
        return change.build();
    }

    public MatchResult setLobbySpawn(LocationPos pos) {
        ensureArenaEditable();
        LocationPos normalized = fr.deffohn.bannerdefender.domain.spawn.TeleportLocationRules.normalize(
                Objects.requireNonNull(pos, "pos")
        );
        fr.deffohn.bannerdefender.domain.spawn.TeleportLocationRules.ensureDistinctAmongArenaTeleports(
                normalized,
                arena,
                fr.deffohn.bannerdefender.domain.spawn.TeleportLocationRules.TeleportKind.LOBBY
        );
        arena = arena.withLobbySpawn(normalized);
        Change change = new Change();
        change.effect(SideEffect.Broadcast.of("arena-lobby-set"));
        return change.build();
    }

    public MatchResult setDefenderSpawn(LocationPos pos) {
        ensureArenaEditable();
        LocationPos normalized = fr.deffohn.bannerdefender.domain.spawn.TeleportLocationRules.normalize(
                Objects.requireNonNull(pos, "pos")
        );
        fr.deffohn.bannerdefender.domain.spawn.TeleportLocationRules.ensureDistinctAmongArenaTeleports(
                normalized,
                arena,
                fr.deffohn.bannerdefender.domain.spawn.TeleportLocationRules.TeleportKind.DEFENDERS
        );
        arena = arena.withDefenderSpawn(normalized);
        Change change = new Change();
        change.effect(SideEffect.Broadcast.of("arena-defenders-set"));
        return change.build();
    }

    public MatchResult addAttackerListSpawn(LocationPos pos) {
        ensureArenaEditable();
        LocationPos normalized = fr.deffohn.bannerdefender.domain.spawn.TeleportLocationRules.normalize(
                Objects.requireNonNull(pos, "pos")
        );
        fr.deffohn.bannerdefender.domain.spawn.TeleportLocationRules.ensureDistinctAmongArenaTeleports(
                normalized,
                arena,
                fr.deffohn.bannerdefender.domain.spawn.TeleportLocationRules.TeleportKind.ATTACKER_LIST
        );
        arena = arena.withAddedAttackerListSpawn(normalized);
        Change change = new Change();
        change.effect(SideEffect.Broadcast.of("arena-attackers-set"));
        return change.build();
    }

    public MatchResult syncAttackerSpawns(AttackerSpawnRepartition repartition) {
        ensureArenaEditable();
        arena = arena.withAttackerSpawns(Objects.requireNonNull(repartition, "repartition"));
        Change change = new Change();
        change.effect(SideEffect.Broadcast.of("arena-attackers-set"));
        return change.build();
    }

    public MatchResult setBanner(BlockPos bannerPos, BlockPos supportPos) {
        ensureArenaEditable();
        arena = arena.withBanner(
                Objects.requireNonNull(bannerPos, "bannerPos"),
                Objects.requireNonNull(supportPos, "supportPos")
        );
        banner = bannerFromArena(arena);
        Change change = new Change();
        change.effect(SideEffect.Broadcast.of("arena-banner-set", bannerPos.toString()));
        return change.build();
    }

    public boolean bannerProtectionActive() {
        return mainPhase == MainPhase.STARTING || mainPhase == MainPhase.INGAME;
    }

    public boolean isProtectedObjectiveBlock(BlockPos broken) {
        Objects.requireNonNull(broken, "broken");
        if (!banner.isProtectedBlock(broken)) {
            return false;
        }
        if (mainPhase == MainPhase.STARTING) {
            return true;
        }
        if (mainPhase == MainPhase.INGAME && gamePhase != GamePhase.ASSAULT) {
            return true;
        }
        if (mainPhase == MainPhase.INGAME && gamePhase == GamePhase.ASSAULT) {
            return arena.bannerSupportPosition().map(support -> support.sameBlock(broken)).orElse(false);
        }
        return false;
    }

    public boolean isCombatMovementLocked(PlayerId playerId) {
        Participant participant = participants.get(playerId);
        if (participant == null || !participant.online()) {
            return false;
        }
        if (matchPaused && (mainPhase == MainPhase.STARTING || mainPhase == MainPhase.INGAME)) {
            return true;
        }
        if (mainPhase != MainPhase.STARTING) {
            return false;
        }
        return participant.alive() && participant.team().isCombat();
    }

    public boolean isChatMuted(PlayerId playerId) {
        Participant participant = participants.get(playerId);
        return participant != null && participant.isNoGhostDeath(time.epochMillis());
    }

    public boolean startingDamageImmunity() {
        return mainPhase == MainPhase.STARTING;
    }

    private MatchResult tickStarting() {
        Change change = new Change();
        if (!pendingAttackerPlacements.isEmpty()) {
            AttackerPlacement next = pendingAttackerPlacements.removeFirst();
            schedulePlayerAction(
                    next.playerId(),
                    new PlayerGameAction.SetGameMode(SideEffect.GameMode.ADVENTURE),
                    change
            );
            schedulePlayerAction(next.playerId(), new PlayerGameAction.Teleport(next.location()), change);
            if (pendingAttackerPlacements.isEmpty() && !startingCountdownStarted) {
                armStartingCountdown(change);
            }
            return change.build();
        }
        if (!startingCountdownStarted) {
            armStartingCountdown(change);
            return change.build();
        }
        clock.setStartingCountdownRemaining(clock.startingCountdownRemaining() - 1);
        if (clock.startingCountdownRemaining() <= 0) {
            return beginInGame();
        }
        change.effect(new SideEffect.StartingCountdownTitle(clock.startingCountdownRemaining()));
        if (clock.startingCountdownRemaining() <= 5 || clock.startingCountdownRemaining() % 10 == 0) {
            change.effect(SideEffect.Broadcast.of("match-countdown", clock.startingCountdownRemaining()));
        }
        return change.build();
    }

    private MatchResult beginInGame() {
        pendingAttackerPlacements.clear();
        startingCountdownStarted = false;
        Change change = new Change();
        if (mainPhase == MainPhase.LOBBY) {
            clearCombatInventories(change);
        }
        change.enterInGame(GamePhase.LANDING);
        clock.setStartingCountdownRemaining(0);
        clock.setElapsedSeconds(0);
        clock.setStartedAtEpochMillis(time.epochMillis());
        int landingDuration = rules.preparationDelaySeconds();
        clock.setLandingRemaining(landingDuration);
        clock.setAssaultCountdownRemaining(0);
        pvpEnabled = false;
        change.event(new DomainEvent.MatchStarted(clock.startedAtEpochMillis()));
        change.effect(new SideEffect.SetPvpEnabled(false));
        if (landingDuration > 0) {
            change.effect(SideEffect.Broadcast.of("match-landing-started", landingDuration));
        }
        placePlayers(change);
        if (landingDuration == 0) {
            transitionToPreparation(change);
        }
        return change.build();
    }

    private MatchResult tickLanding() {
        Change change = new Change();
        tickNoGhostDefenders(change);
        pvpEnabled = false;
        if (clock.landingRemaining() > 0) {
            clock.setLandingRemaining(clock.landingRemaining() - 1);
            if (clock.landingRemaining() <= 5 || clock.landingRemaining() % 10 == 0) {
                change.effect(SideEffect.Broadcast.of("match-landing-countdown", clock.landingRemaining()));
            }
            if (clock.landingRemaining() == 0) {
                transitionToPreparation(change);
            }
        }
        clock.setElapsedSeconds(clock.elapsedSeconds() + 1);
        return checkMaxDuration(change);
    }

    private void transitionToPreparation(Change change) {
        change.gamePhase(GamePhase.PREPARATION);
        int assaultDelay = rules.assaultDelaySeconds();
        clock.setAssaultCountdownRemaining(assaultDelay);
        pvpEnabled = true;
        change.event(new DomainEvent.PvpUnlocked(time.epochMillis()));
        change.effect(new SideEffect.SetPvpEnabled(true));
        change.effect(SideEffect.Broadcast.of("match-preparation-started"));
        if (assaultDelay == 0) {
            transitionToAssault(change);
        } else {
            change.effect(SideEffect.Broadcast.of("match-assault-countdown", assaultDelay));
        }
    }

    private MatchResult tickPreparation() {
        Change change = new Change();
        tickNoGhostDefenders(change);
        pvpEnabled = true;
        if (clock.assaultCountdownRemaining() > 0) {
            clock.setAssaultCountdownRemaining(clock.assaultCountdownRemaining() - 1);
            if (clock.assaultCountdownRemaining() <= 5 || clock.assaultCountdownRemaining() % 10 == 0) {
                change.effect(SideEffect.Broadcast.of("match-assault-countdown", clock.assaultCountdownRemaining()));
            }
            if (clock.assaultCountdownRemaining() == 0) {
                transitionToAssault(change);
            }
        }
        clock.setElapsedSeconds(clock.elapsedSeconds() + 1);
        return checkMaxDuration(change);
    }

    private MatchResult tickAssault() {
        Change change = new Change();
        tickNoGhostDefenders(change);
        clock.setElapsedSeconds(clock.elapsedSeconds() + 1);
        return checkMaxDuration(change);
    }

    private MatchResult checkMaxDuration(Change change) {
        if (rules.maxDurationSeconds() > 0 && clock.elapsedSeconds() >= rules.maxDurationSeconds()) {
            if (rules.defendersWinOnTimeout()) {
                return finish(Winner.DEFENDERS, WinReason.TIME_EXPIRED, Optional.empty(), change);
            }
            return finish(Winner.NONE, WinReason.TIME_EXPIRED, Optional.empty(), change);
        }
        return change.build();
    }

    private void transitionToAssault(Change change) {
        change.gamePhase(GamePhase.ASSAULT);
        clock.setAssaultCountdownRemaining(0);
        pvpEnabled = true;
        change.effect(new SideEffect.SetPvpEnabled(true));
        change.effect(SideEffect.Broadcast.of("match-assault-started"));
    }

    private void setAdventureForOnlineParticipants(Change change) {
        for (Participant participant : participants.values()) {
            if (participant.alive() && participant.team().isCombat()) {
                schedulePlayerAction(
                        participant.id(),
                        new PlayerGameAction.SetGameMode(SideEffect.GameMode.ADVENTURE),
                        change
                );
            }
        }
    }

    private MatchResult finish(Winner nextWinner, WinReason reason, Optional<PlayerId> individual, Change change) {
        this.winner = nextWinner;
        this.winReason = reason;
        this.individualVictor = individual.orElse(null);
        pvpEnabled = false;
        change.enterEnding();
        change.effect(new SideEffect.SetPvpEnabled(false));
        change.effect(new SideEffect.AnnounceVictory(
                VictoryMessages.forOutcome(nextWinner, reason, individual)
        ));
        for (Participant participant : participants.values()) {
            schedulePlayerAction(
                    participant.id(),
                    new PlayerGameAction.SetGameMode(SideEffect.GameMode.SPECTATOR),
                    change
            );
            teleportLobby(participant.id(), change);
        }
        return change.build();
    }

    private MatchResult applyDefenderFatalHit(Participant participant, java.util.Optional<PlayerId> killer) {
        if (rules.defenderHardcore()) {
            Change change = new Change();
            eliminate(participant, killer, change);
            return checkEliminationWipe(change);
        }
        Change change = new Change();
        announceCombatDeath(participant.id(), killer, change);
        teleportLobby(participant.id(), change);
        int cooldownSeconds = rules.defenderPreventRespawnCountdownSeconds();
        long until = time.epochMillis() + (cooldownSeconds * 1000L);
        participant.setNoGhostDeathUntilEpochMillis(until);
        schedulePlayerAction(
                participant.id(),
                new PlayerGameAction.SetGameMode(SideEffect.GameMode.ADVENTURE),
                change
        );
        if (participant.online()) {
            change.effect(new SideEffect.DefenderRespawnCountdown(participant.id(), cooldownSeconds));
        }
        change.effect(new SideEffect.RefreshPlayerList());
        return change.build();
    }

    private MatchResult checkEliminationWipe(Change change) {
        if (gamePhase == GamePhase.LANDING
                || gamePhase == GamePhase.PREPARATION
                || gamePhase == GamePhase.ASSAULT) {
            Winner wipe = wipedWinner();
            if (wipe != Winner.NONE) {
                return finish(wipe, WinReason.ALL_ATTACKERS_DEAD, Optional.empty(), change);
            }
        }
        return change.build();
    }

    private void clearCombatInventories(Change change) {
        for (Participant participant : participants.values()) {
            if (participant.alive() && participant.team().isCombat()) {
                schedulePlayerAction(participant.id(), new PlayerGameAction.ClearInventory(), change);
                schedulePlayerAction(participant.id(), new PlayerGameAction.ReplenishVitals(), change);
            }
        }
    }

    private void tickNoGhostDefenders(Change change) {
        long now = time.epochMillis();
        for (Participant participant : participants.values()) {
            if (participant.team() != TeamId.DEFENDERS) {
                continue;
            }
            long until = participant.noGhostDeathUntilEpochMillis();
            if (until <= 0) {
                continue;
            }
            if (until <= now) {
                participant.clearNoGhostDeath();
                if (participant.alive()) {
                    arena.defenderSpawn().ifPresent(spawn -> schedulePlayerAction(
                            participant.id(),
                            new PlayerGameAction.Teleport(spawn),
                            change
                    ));
                    schedulePlayerAction(
                            participant.id(),
                            new PlayerGameAction.SetGameMode(SideEffect.GameMode.SURVIVAL),
                            change
                    );
                    change.effect(new SideEffect.RefreshPlayerList());
                }
                continue;
            }
            if (!participant.online()) {
                continue;
            }
            int remaining = (int) ((until - now + 999) / 1000);
            change.effect(new SideEffect.DefenderRespawnCountdown(participant.id(), remaining));
        }
    }

    private void announceCombatDeath(
            PlayerId victim,
            java.util.Optional<PlayerId> killer,
            Change change
    ) {
        if (killer.isPresent()) {
            change.effect(SideEffect.DeathAnnouncement.of(victim, "player-death-slain", victim, killer.get()));
        } else {
            change.effect(SideEffect.DeathAnnouncement.of(victim, "player-death", victim));
        }
    }

    private void eliminate(Participant participant, java.util.Optional<PlayerId> killer, Change change) {
        TeamId team = participant.team();
        announceCombatDeath(participant.id(), killer, change);
        participant.setAlive(false);
        change.event(new DomainEvent.PlayerEliminated(participant.id(), team, time.epochMillis()));
        change.effect(SideEffect.Broadcast.of("player-eliminated", participant.id()));
        schedulePlayerAction(
                participant.id(),
                new PlayerGameAction.SetGameMode(SideEffect.GameMode.SPECTATOR),
                change
        );
        teleportLobby(participant.id(), change);
        schedulePlayerAction(
                participant.id(),
                PlayerGameAction.ShowMessage.of("player-eliminated-you"),
                change
        );
    }

    private void abortStarting(Change change) {
        clock.setStartingCountdownRemaining(0);
        pvpEnabled = false;
        change.enterLobby();
        change.effect(new SideEffect.SetPvpEnabled(false));
        change.effect(SideEffect.Broadcast.of("match-aborted"));
        for (Participant participant : participants.values()) {
            if (!participant.online()) {
                continue;
            }
            participant.setAlive(true);
            change.effect(new SideEffect.SetGameMode(participant.id(), SideEffect.GameMode.ADVENTURE));
            teleportLobby(participant.id(), change);
        }
    }

    private void applyReset(MatchRules newRules, ArenaConfig newArena, Change change) {
        List<PlayerId> online = new ArrayList<>();
        for (Participant participant : participants.values()) {
            if (participant.online()) {
                online.add(participant.id());
            }
        }
        this.rules = Objects.requireNonNull(newRules, "rules");
        this.arena = newArena == null ? ArenaConfig.empty() : newArena;
        this.banner = bannerFromArena(this.arena);
        this.clock.reset();
        this.pvpEnabled = false;
        this.winner = Winner.NONE;
        this.winReason = WinReason.NONE;
        this.individualVictor = null;
        attackerSpawnAssignments.clear();
        pendingAttackerPlacements.clear();
        startingCountdownStarted = false;
        startingRosterDefenders = 0;
        startingRosterAttackers = 0;
        matchPaused = false;
        participants.clear();
        if (mainPhase != MainPhase.LOBBY) {
            change.enterLobby();
        }
        for (PlayerId playerId : online) {
            participants.put(playerId, new Participant(playerId));
            change.effect(new SideEffect.SetGameMode(playerId, SideEffect.GameMode.ADVENTURE));
            teleportLobby(playerId, change);
        }
        change.effect(new SideEffect.SetPvpEnabled(false));
        change.effect(SideEffect.Broadcast.of("match-reset"));
    }

    private void placePlayers(Change change) {
        placeCombatantsAtSpawns(change, SideEffect.GameMode.SURVIVAL);
    }

    private void placeCombatantsAtSpawns(Change change, SideEffect.GameMode mode) {
        for (Participant participant : participants.values()) {
            if (!participant.online()) {
                if (participant.team().isCombat()) {
                    participant.setAlive(false);
                }
            }
        }
        placeDefendersAtSpawns(change, mode);
        placeAttackersFromAssignments(change, mode);
        for (Participant participant : participants.values()) {
            if (!participant.online()) {
                continue;
            }
            if (!participant.alive() || !participant.team().isCombat()) {
                participant.setAlive(false);
                change.effect(new SideEffect.SetGameMode(participant.id(), SideEffect.GameMode.SPECTATOR));
                teleportLobby(participant.id(), change);
            }
        }
    }

    private void placeDefendersAtSpawns(Change change, SideEffect.GameMode mode) {
        int defenders = 0;
        LocationPos defenderSpawn = arena.defenderSpawn().orElseThrow();
        for (Participant participant : participants.values()) {
            if (participant.alive() && participant.team() == TeamId.DEFENDERS) {
                schedulePlayerAction(
                        participant.id(),
                        new PlayerGameAction.SetGameMode(mode),
                        change
                );
                schedulePlayerAction(
                        participant.id(),
                        new PlayerGameAction.Teleport(offset(defenderSpawn, defenders)),
                        change
                );
                defenders++;
            }
        }
    }

    private void placeAttackersFromAssignments(Change change, SideEffect.GameMode mode) {
        for (Participant participant : participants.values()) {
            if (!participant.alive() || participant.team() != TeamId.ATTACKERS) {
                continue;
            }
            LocationPos spawn = attackerSpawnAssignments.get(participant.id());
            if (spawn == null) {
                continue;
            }
            schedulePlayerAction(participant.id(), new PlayerGameAction.SetGameMode(mode), change);
            schedulePlayerAction(participant.id(), new PlayerGameAction.Teleport(spawn), change);
        }
    }

    private static BannerObjective bannerFromArena(ArenaConfig arenaConfig) {
        return new BannerObjective(
                arenaConfig.bannerPosition().orElse(null),
                arenaConfig.bannerSupportPosition().orElse(null)
        );
    }

    private static LocationPos offset(LocationPos origin, int index) {
        return new LocationPos(origin.world(), origin.x() + (index * 2.0), origin.y(), origin.z(), origin.yaw(), origin.pitch());
    }

    private void teleportLobby(PlayerId playerId, Change change) {
        arena.lobbySpawn().ifPresent(spawn ->
                schedulePlayerAction(playerId, new PlayerGameAction.Teleport(spawn), change)
        );
    }

    private void restoreActiveCombatant(Participant participant, Change change) {
        participant.setOnline(true);
        drainPendingActions(participant, change);
        long now = time.epochMillis();
        SideEffect.GameMode mode;
        if (mainPhase == MainPhase.STARTING) {
            mode = SideEffect.GameMode.ADVENTURE;
        } else if (participant.isNoGhostDeath(now)) {
            mode = SideEffect.GameMode.ADVENTURE;
        } else {
            mode = SideEffect.GameMode.SURVIVAL;
        }
        schedulePlayerAction(participant.id(), new PlayerGameAction.SetGameMode(mode), change);
        if (mainPhase == MainPhase.STARTING) {
            scheduleTeamSpawnTeleport(participant, change);
        }
        change.effect(SideEffect.MessagePlayer.of(participant.id(), "player-reconnection"));
        if (matchPaused) {
            change.effect(SideEffect.MessagePlayer.of(participant.id(), "player-match-paused"));
            change.effect(new SideEffect.MatchPauseVisuals());
        }
        change.effect(new SideEffect.RefreshPlayerList());
    }

    private void scheduleTeamSpawnTeleport(Participant participant, Change change) {
        if (participant.team() == TeamId.DEFENDERS) {
            arena.defenderSpawn().ifPresent(spawn ->
                    schedulePlayerAction(participant.id(), new PlayerGameAction.Teleport(spawn), change)
            );
        } else if (participant.team() == TeamId.ATTACKERS) {
            LocationPos spawn = attackerSpawnAssignments.get(participant.id());
            if (spawn != null) {
                schedulePlayerAction(participant.id(), new PlayerGameAction.Teleport(spawn), change);
            }
        }
    }

    private void schedulePlayerAction(PlayerId playerId, PlayerGameAction action, Change change) {
        Participant participant = participants.get(playerId);
        if (participant == null) {
            return;
        }
        if (participant.online()) {
            PlayerGameActions.emit(playerId, action, change::effect);
        } else {
            participant.enqueuePending(action);
        }
    }

    private void drainPendingActions(Participant participant, Change change) {
        if (!participant.online()) {
            return;
        }
        for (PlayerGameAction action : participant.drainPending()) {
            PlayerGameActions.emit(participant.id(), action, change::effect);
        }
    }

    private void prepareAttackerPlacements(AttackerSpawnSanitizer sanitizer) {
        attackerSpawnAssignments.clear();
        pendingAttackerPlacements.clear();
        startingCountdownStarted = false;
        int attackerCount = countAlive(TeamId.ATTACKERS);
        if (attackerCount == 0) {
            return;
        }
        List<PlayerId> attackerIds = participants.values().stream()
                .filter(participant -> participant.alive()
                        && participant.team() == TeamId.ATTACKERS)
                .map(Participant::id)
                .sorted(Comparator.comparing(id -> id.value().toString()))
                .toList();
        List<LocationPos> planned = arena.attackerSpawns().planSpawns(attackerCount);
        for (int index = 0; index < attackerIds.size(); index++) {
            LocationPos sanitized = sanitizer.sanitize(planned.get(index));
            PlayerId playerId = attackerIds.get(index);
            attackerSpawnAssignments.put(playerId, sanitized);
            pendingAttackerPlacements.addLast(new AttackerPlacement(playerId, sanitized));
        }
    }

    private void armStartingCountdown(Change change) {
        startingCountdownStarted = true;
        change.effect(SideEffect.Broadcast.of("match-countdown", clock.startingCountdownRemaining()));
        change.effect(new SideEffect.StartingCountdownTitle(clock.startingCountdownRemaining()));
    }

    private BannerBreakResult rejected(PlayerId playerId, String messageKey) {
        Change change = new Change();
        change.effect(SideEffect.MessagePlayer.of(playerId, messageKey));
        return new BannerBreakResult(BannerBreakResult.Decision.REJECTED, change.build());
    }

    private void ensureArenaEditable() {
        if (mainPhase != MainPhase.LOBBY) {
            throw new DomainException("Arena can only be edited in the lobby");
        }
    }

    private boolean belowMinimum() {
        return countOnlineAlive(TeamId.DEFENDERS) < rules.minDefenders()
                || countOnlineAlive(TeamId.ATTACKERS) < rules.minAttackers();
    }

    private boolean shouldAbortStarting() {
        return belowMinimum() || belowStartingOnlinePercent();
    }

    private boolean belowStartingOnlinePercent() {
        int percentThreshold = rules.startingAbortOnlinePercent();
        if (startingRosterDefenders > 0) {
            int defendersOnline = countOnlineAlive(TeamId.DEFENDERS);
            int defendersPercent = (defendersOnline * 100) / startingRosterDefenders;
            if (defendersPercent < percentThreshold) {
                return true;
            }
        }
        if (startingRosterAttackers > 0) {
            int attackersOnline = countOnlineAlive(TeamId.ATTACKERS);
            int attackersPercent = (attackersOnline * 100) / startingRosterAttackers;
            if (attackersPercent < percentThreshold) {
                return true;
            }
        }
        return false;
    }

    private Winner wipedWinner() {
        if (countOnlineAlive(TeamId.ATTACKERS) == 0 && countAlive(TeamId.ATTACKERS) > 0) {
            return Winner.NONE;
        }
        if (countAlive(TeamId.ATTACKERS) == 0) {
            return Winner.DEFENDERS;
        }
        return Winner.NONE;
    }

    private int countAlive(TeamId team) {
        int count = 0;
        for (Participant participant : participants.values()) {
            if (participant.team() == team && participant.alive()) {
                count++;
            }
        }
        return count;
    }

    private int countOnlineAlive(TeamId team) {
        int count = 0;
        for (Participant participant : participants.values()) {
            if (participant.team() == team && participant.alive() && participant.online()) {
                count++;
            }
        }
        return count;
    }

    private final class Change {
        private final List<SideEffect> effects = new ArrayList<>();
        private final List<DomainEvent> events = new ArrayList<>();

        private void effect(SideEffect effect) {
            effects.add(effect);
        }

        private void event(DomainEvent event) {
            events.add(event);
        }

        private void enterStarting() {
            applyPhase(MainPhase.STARTING, null);
        }

        private void enterInGame(GamePhase initialGamePhase) {
            applyPhase(MainPhase.INGAME, initialGamePhase);
        }

        private void enterLobby() {
            applyPhase(MainPhase.LOBBY, null);
        }

        private void enterEnding() {
            applyPhase(MainPhase.ENDINGGAME, null);
        }

        private void gamePhase(GamePhase next) {
            applyPhase(MainPhase.INGAME, next);
        }

        private void applyPhase(MainPhase nextMain, GamePhase nextGame) {
            MainPhase fromMain = Match.this.mainPhase;
            GamePhase fromGame = Match.this.gamePhase;
            if (fromMain == nextMain && fromGame == nextGame) {
                return;
            }
            boolean mainChanged = fromMain != nextMain;
            Match.this.mainPhase = nextMain;
            Match.this.gamePhase = nextGame;
            events.add(new DomainEvent.PhaseChanged(fromMain, nextMain, fromGame, nextGame, time.epochMillis()));
            if (mainChanged) {
                Match.this.arena.lobbySpawn().ifPresent(spawn -> effect(new SideEffect.DayTime(
                        spawn.world(),
                        DayTimeControl.forMainPhaseTransition(fromMain, nextMain)
                )));
            }
        }

        private MatchResult build() {
            effects.add(new SideEffect.UpdateScoreboard(snapshot()));
            return new MatchResult(effects, events);
        }

        private MatchResult buildWithoutScoreboard() {
            return new MatchResult(effects, events);
        }
    }
}
