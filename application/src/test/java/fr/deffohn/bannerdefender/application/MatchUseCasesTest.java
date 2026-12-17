package fr.deffohn.bannerdefender.application;

import fr.deffohn.bannerdefender.application.service.ApplicationServices;
import fr.deffohn.bannerdefender.domain.BannerBreakResult;
import fr.deffohn.bannerdefender.domain.MatchResult;
import fr.deffohn.bannerdefender.domain.effect.SideEffect;
import fr.deffohn.bannerdefender.domain.event.DomainEvent;
import fr.deffohn.bannerdefender.domain.exception.DomainException;
import fr.deffohn.bannerdefender.domain.model.BlockPos;
import fr.deffohn.bannerdefender.domain.model.LocationPos;
import fr.deffohn.bannerdefender.domain.model.MainPhase;
import fr.deffohn.bannerdefender.domain.model.PlayerId;
import fr.deffohn.bannerdefender.domain.match.arena.ArenaConfig;
import fr.deffohn.bannerdefender.domain.match.phase.GamePhase;
import fr.deffohn.bannerdefender.domain.match.MatchRules;
import fr.deffohn.bannerdefender.domain.match.state.MatchSnapshot;
import fr.deffohn.bannerdefender.domain.match.team.TeamId;
import fr.deffohn.bannerdefender.domain.match.outcome.WinReason;
import fr.deffohn.bannerdefender.domain.match.outcome.Winner;
import fr.deffohn.bannerdefender.domain.port.TimeProvider;
import fr.deffohn.bannerdefender.domain.port.AttackerSpawnSanitizer;
import fr.deffohn.bannerdefender.domain.repository.InMemoryMatchRepository;
import fr.deffohn.bannerdefender.domain.spawn.ListAttackerSpawns;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MatchUseCasesTest {
    private static final long FIXED_TIME = 1_700_000_000_000L;
    private static final BlockPos BANNER = new BlockPos("world", 10, 80, 10);
    private static final BlockPos BANNER_SUPPORT = new BlockPos("world", 10, 79, 10);
    private static final LocationPos ATTACKER_SPAWN_A = LocationPos.of("world", -30.5, 64, -30.5);
    private static final LocationPos ATTACKER_SPAWN_B = LocationPos.of("world", -28.5, 64, -32.5);
    private static final BlockPos OTHER_BLOCK = new BlockPos("world", 1, 2, 3);

    private final TimeProvider time = () -> FIXED_TIME;
    private InMemoryMatchRepository matches;
    private ApplicationServices app;
    private PlayerId defender;
    private PlayerId attacker;
    private PlayerId secondDefender;

    @BeforeEach
    void setUp() {
        matches = new InMemoryMatchRepository();
        app = new ApplicationServices(matches, time);
        defender = PlayerId.of(UUID.fromString("00000000-0000-0000-0000-000000000001"));
        attacker = PlayerId.of(UUID.fromString("00000000-0000-0000-0000-000000000002"));
        secondDefender = PlayerId.of(UUID.fromString("00000000-0000-0000-0000-000000000003"));
    }

    @Test
    void createMatchOpensLobby() {
        MatchResult result = app.createOrReset().execute(rules(3, 2, 10, 600, true), readyArena());

        MatchSnapshot status = app.getMatchStatus().execute();
        assertThat(status.mainPhase()).isEqualTo(MainPhase.LOBBY);
        assertThat(status.gamePhase()).isNull();
        assertThat(status.arenaReady()).isTrue();
        assertThat(result.effects()).anyMatch(SideEffect.UpdateScoreboard.class::isInstance);
        assertThat(broadcasts(result)).contains("match-lobby");
    }

    @Test
    void joinAndLeaveTeamOnlyInLobby() {
        openReadyLobby();

        app.joinTeam().execute(defender, TeamId.DEFENDERS);
        app.joinTeam().execute(attacker, TeamId.ATTACKERS);
        assertThat(matches.load().orElseThrow().participant(defender).team()).isEqualTo(TeamId.DEFENDERS);

        app.leaveTeam().execute(defender);
        assertThat(matches.load().orElseThrow().participant(defender).team()).isEqualTo(TeamId.SPECTATOR);

        assertThatThrownBy(() -> app.joinTeam().execute(defender, TeamId.SPECTATOR))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("defenders or attackers");
    }

    @Test
    void startRequiresArenaAndBothTeams() {
        app.createOrReset().execute(rules(3, 2, 10, 600, true), ArenaConfig.empty());
        app.joinTeam().execute(defender, TeamId.DEFENDERS);
        app.joinTeam().execute(attacker, TeamId.ATTACKERS);
        assertThatThrownBy(() -> app.startMatchCountdown().execute(rules(3, 2, 10, 600, true), AttackerSpawnSanitizer.IDENTITY))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("Arena is not ready");

        app.createOrReset().execute(rules(3, 2, 10, 600, true), readyArena());
        assertThatThrownBy(() -> app.startMatchCountdown().execute(rules(3, 2, 10, 600, true), AttackerSpawnSanitizer.IDENTITY))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("Not enough players");
    }

    @Test
    void startingLandingPreparationThenAssault() {
        openReadyLobby();
        seatBothTeams();

        MatchResult started = app.startMatchCountdown().execute(rules(3, 2, 10, 600, true), AttackerSpawnSanitizer.IDENTITY);
        assertThat(app.getMatchStatus().execute().mainPhase()).isEqualTo(MainPhase.STARTING);
        assertThat(app.getMatchStatus().execute().gamePhase()).isNull();
        assertThat(app.getMatchStatus().execute().startingCountdownRemaining()).isEqualTo(3);
        assertThat(app.getMatchStatus().execute().pvpEnabled()).isFalse();
        assertThat(started.effects()).anyMatch(effect -> effect instanceof SideEffect.SetGameMode mode
                && mode.playerId().equals(defender)
                && mode.gameMode() == SideEffect.GameMode.ADVENTURE);

        for (int i = 0; i < 4; i++) {
            app.tickMatch().execute();
        }

        MatchSnapshot afterStart = app.getMatchStatus().execute();
        assertThat(afterStart.mainPhase()).isEqualTo(MainPhase.INGAME);
        assertThat(afterStart.gamePhase()).isEqualTo(GamePhase.LANDING);
        assertThat(afterStart.landingRemaining()).isEqualTo(2);
        assertThat(afterStart.pvpEnabled()).isFalse();

        app.tickMatch().execute();
        app.tickMatch().execute();

        MatchSnapshot inPrep = app.getMatchStatus().execute();
        assertThat(inPrep.gamePhase()).isEqualTo(GamePhase.PREPARATION);
        assertThat(inPrep.pvpEnabled()).isTrue();
        assertThat(inPrep.assaultCountdownRemaining()).isEqualTo(10);
        assertThat(matches.load().orElseThrow().combatPvpAllowed()).isTrue();

        MatchResult assault = MatchResult.empty();
        for (int i = 0; i < 10; i++) {
            assault = app.tickMatch().execute();
        }
        assertThat(app.getMatchStatus().execute().gamePhase()).isEqualTo(GamePhase.ASSAULT);
        assertThat(assault.effects()).anyMatch(effect -> effect instanceof SideEffect.Broadcast broadcast
                && broadcast.messageKey().equals("match-assault-started"));
    }

    @Test
    void cannotChangeTeamOnceMatchLeavesLobby() {
        runMatch(rules(0, 0, 0, 30, true));
        assertThatThrownBy(() -> app.joinTeam().execute(defender, TeamId.ATTACKERS))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("lobby");
        assertThatThrownBy(() -> app.leaveTeam().execute(attacker))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("lobby");
        assertThatThrownBy(() -> app.startMatchCountdown().execute(rules(3, 2, 10, 600, true), AttackerSpawnSanitizer.IDENTITY))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("lobby");
    }

    @Test
    void bannerBreakOutsideRunningIsRejected() {
        openReadyLobby();
        seatBothTeams();

        BannerBreakResult lobby = app.handleBannerBreak().execute(attacker, BANNER);
        assertThat(lobby.decision()).isEqualTo(BannerBreakResult.Decision.REJECTED);
        assertThat(app.getMatchStatus().execute().mainPhase()).isEqualTo(MainPhase.LOBBY);

        app.startMatchCountdown().execute(rules(3, 2, 10, 600, true), AttackerSpawnSanitizer.IDENTITY);
        BannerBreakResult starting = app.handleBannerBreak().execute(attacker, BANNER);
        assertThat(starting.decision()).isEqualTo(BannerBreakResult.Decision.REJECTED);
    }

    @Test
    void bannerBreakIgnoredForOtherBlocksAndRejectedForDefendersOrLockedAssault() {
        runMatch(rules(0, 0, 2, 30, true));

        BannerBreakResult other = app.handleBannerBreak().execute(attacker, OTHER_BLOCK);
        assertThat(other.decision()).isEqualTo(BannerBreakResult.Decision.NOT_THE_BANNER);

        BannerBreakResult locked = app.handleBannerBreak().execute(attacker, BANNER);
        assertThat(locked.decision()).isEqualTo(BannerBreakResult.Decision.REJECTED);
        assertThat(messagesTo(locked.result(), attacker)).contains("banner-assault-locked");

        app.tickMatch().execute();
        app.tickMatch().execute();
        BannerBreakResult defenderBreak = app.handleBannerBreak().execute(defender, BANNER);
        assertThat(defenderBreak.decision()).isEqualTo(BannerBreakResult.Decision.REJECTED);
        assertThat(messagesTo(defenderBreak.result(), defender)).contains("banner-attackers-only");
        assertThat(app.getMatchStatus().execute().gamePhase()).isEqualTo(GamePhase.ASSAULT);
    }

    @Test
    void attackerDestroysBannerAndWins() {
        runMatch(rules(0, 0, 0, 30, true));

        BannerBreakResult result = app.handleBannerBreak().execute(attacker, BANNER);
        assertThat(result.decision()).isEqualTo(BannerBreakResult.Decision.DESTROYED);
        assertThat(result.result().events()).anyMatch(DomainEvent.BannerDestroyed.class::isInstance);

        MatchSnapshot status = app.getMatchStatus().execute();
        assertThat(status.mainPhase()).isEqualTo(MainPhase.ENDINGGAME);
        assertThat(status.gamePhase()).isNull();
        assertThat(status.winner()).isEqualTo(Winner.ATTACKERS);
        assertThat(status.winReason()).isEqualTo(WinReason.BANNER_DESTROYED);
        assertThat(status.pvpEnabled()).isFalse();
        assertThat(result.result().effects()).anyMatch(SideEffect.AnnounceVictory.class::isInstance);
    }

    @Test
    void defendersWinWhenTimeExpires() {
        runMatch(rules(0, 0, 0, 2, true));
        app.tickMatch().execute();
        MatchResult result = app.tickMatch().execute();

        MatchSnapshot status = app.getMatchStatus().execute();
        assertThat(status.mainPhase()).isEqualTo(MainPhase.ENDINGGAME);
        assertThat(status.gamePhase()).isNull();
        assertThat(status.winner()).isEqualTo(Winner.DEFENDERS);
        assertThat(status.winReason()).isEqualTo(WinReason.TIME_EXPIRED);
        assertThat(result.effects()).anyMatch(SideEffect.AnnounceVictory.class::isInstance);
    }

    @Test
    void timeoutWithoutDefenderWinEndsWithoutAWinner() {
        runMatch(rules(0, 0, 0, 1, false));
        app.tickMatch().execute();
        assertThat(app.getMatchStatus().execute().winner()).isEqualTo(Winner.NONE);
        assertThat(app.getMatchStatus().execute().winReason()).isEqualTo(WinReason.TIME_EXPIRED);
    }

    @Test
    void defenderDeathEliminatesWhenHardcoreWithoutAutoAttackerWin() {
        runMatch(rules(0, 0, 0, 30, true, true));

        MatchResult result = app.handlePlayerDeath().execute(defender);
        assertThat(matches.load().orElseThrow().participant(defender).alive()).isFalse();
        assertThat(result.effects()).anyMatch(SideEffect.DeathAnnouncement.class::isInstance);
        assertThat(app.getMatchStatus().execute().winner()).isEqualTo(Winner.NONE);
        assertThat(app.getMatchStatus().execute().mainPhase()).isEqualTo(MainPhase.INGAME);
    }

    @Test
    void deathInLobbyDoesNothing() {
        openReadyLobby();
        seatBothTeams();
        MatchResult result = app.handlePlayerDeath().execute(defender);
        assertThat(result.effects()).isEmpty();
        assertThat(matches.load().orElseThrow().participant(defender).alive()).isTrue();
        assertThat(matches.load().orElseThrow().participant(defender).team()).isEqualTo(TeamId.DEFENDERS);
    }

    @Test
    void wipingAttackersMakesDefendersWin() {
        runMatch(rules(0, 0, 0, 30, true));
        app.handlePlayerDeath().execute(attacker);
        assertThat(app.getMatchStatus().execute().winner()).isEqualTo(Winner.DEFENDERS);
        assertThat(app.getMatchStatus().execute().winReason()).isEqualTo(WinReason.ALL_ATTACKERS_DEAD);
    }

    @Test
    void lateConnectIsSpectatorAndRejoinDoesNotRestoreCombatRole() {
        openReadyLobby();
        app.joinTeam().execute(defender, TeamId.DEFENDERS);
        app.joinTeam().execute(secondDefender, TeamId.DEFENDERS);
        app.joinTeam().execute(attacker, TeamId.ATTACKERS);
        app.startMatchCountdown().execute(rules(3, 2, 10, 600, true), AttackerSpawnSanitizer.IDENTITY);

        PlayerId late = PlayerId.of(UUID.randomUUID());
        MatchResult lateJoin = app.handlePlayerConnect().execute(late);
        assertThat(messagesTo(lateJoin, late)).contains("player-spectating");
        assertThat(matches.load().orElseThrow().participant(late).team()).isEqualTo(TeamId.SPECTATOR);
        assertThat(lateJoin.effects()).anyMatch(effect -> effect instanceof SideEffect.SetGameMode mode
                && mode.gameMode() == SideEffect.GameMode.SPECTATOR);

        app.handlePlayerDisconnect().execute(secondDefender);
        assertThat(matches.load().orElseThrow().participant(secondDefender).alive()).isTrue();
        assertThat(matches.load().orElseThrow().participant(secondDefender).online()).isFalse();
        assertThat(app.getMatchStatus().execute().mainPhase()).isEqualTo(MainPhase.STARTING);

        MatchResult back = app.handlePlayerConnect().execute(secondDefender);
        assertThat(matches.load().orElseThrow().participant(secondDefender).team()).isEqualTo(TeamId.DEFENDERS);
        assertThat(matches.load().orElseThrow().participant(secondDefender).online()).isTrue();
        assertThat(messagesTo(back, secondDefender)).contains("player-reconnection");
        assertThatThrownBy(() -> app.joinTeam().execute(secondDefender, TeamId.DEFENDERS))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("lobby");
    }

    @Test
    void lobbyDisconnectUnassignsTeamAndBroadcasts() {
        openReadyLobby();
        seatBothTeams();
        MatchResult result = app.handlePlayerDisconnect().execute(defender);
        assertThat(matches.load().orElseThrow().participant(defender).team()).isEqualTo(TeamId.SPECTATOR);
        assertThat(broadcasts(result)).doesNotContain("player-left-team-broadcast");
    }

    @Test
    void forceWinEndsMatch() {
        runMatch(rules(0, 0, 0, 30, true));
        MatchResult result = app.forceMatchVictory().execute(Winner.DEFENDERS);
        assertThat(app.getMatchStatus().execute().winner()).isEqualTo(Winner.DEFENDERS);
        assertThat(app.getMatchStatus().execute().winReason()).isEqualTo(WinReason.FORCED_VICTORY);
        assertThat(result.effects()).anyMatch(SideEffect.AnnounceVictory.class::isInstance);
    }

    @Test
    void defenderDeathAppliesRespawnCooldownWhenHardcoreOff() {
        runMatch(rules(0, 3, 2, 30, true, false));
        MatchResult death = app.handlePlayerDeath().execute(defender);
        assertThat(death.effects()).anyMatch(SideEffect.DeathAnnouncement.class::isInstance);
        assertThat(matches.load().orElseThrow().participant(defender).alive()).isTrue();
        assertThat(matches.load().orElseThrow().participant(defender).noGhostDeathUntilEpochMillis())
                .isGreaterThan(FIXED_TIME);
        assertThat(death.effects()).isNotEmpty();
    }

    @Test
    void disconnectDoesNotEndTheMatchByItself() {
        runMatch(rules(0, 0, 0, 30, true));
        MatchResult result = app.handlePlayerDisconnect().execute(defender);
        assertThat(result.effects()).isEmpty();
        assertThat(app.getMatchStatus().execute().mainPhase()).isEqualTo(MainPhase.INGAME);
        assertThat(matches.load().orElseThrow().participant(defender).alive()).isTrue();
        assertThat(matches.load().orElseThrow().participant(defender).online()).isFalse();
    }

    @Test
    void reconnectDuringMatchRestoresDefender() {
        runMatch(rules(0, 0, 0, 30, true));
        app.handlePlayerDisconnect().execute(defender);
        MatchResult result = app.handlePlayerConnect().execute(defender);
        assertThat(messagesTo(result, defender)).contains("player-reconnection");
        assertThat(matches.load().orElseThrow().participant(defender).team()).isEqualTo(TeamId.DEFENDERS);
        assertThat(matches.load().orElseThrow().participant(defender).online()).isTrue();
    }

    @Test
    void unknownDisconnectIsIgnored() {
        openReadyLobby();
        MatchResult result = app.handlePlayerDisconnect().execute(PlayerId.of(UUID.randomUUID()));
        assertThat(result.effects()).isEmpty();
    }

    @Test
    void stopResetsActiveMatchToLobby() {
        runMatch(rules(0, 0, 0, 30, true));
        MatchResult result = app.stopMatch().execute();
        MatchSnapshot status = app.getMatchStatus().execute();
        assertThat(status.mainPhase()).isEqualTo(MainPhase.LOBBY);
        assertThat(status.gamePhase()).isNull();
        assertThat(status.winner()).isEqualTo(Winner.NONE);
        assertThat(status.pvpEnabled()).isFalse();
        assertThat(broadcasts(result)).contains("match-stopped", "match-reset");
        assertThat(matches.load().orElseThrow().participant(defender).team()).isEqualTo(TeamId.SPECTATOR);
    }

    @Test
    void arenaCanOnlyBeEditedInLobby() {
        openReadyLobby();
        LocationPos spawn = LocationPos.of("world", 4, 70, 4);
        app.configureArena().setLobbySpawn(spawn);
        LocationPos stored = matches.load().orElseThrow().arena().lobbySpawn().orElseThrow();
        assertThat(stored.x()).isEqualTo(4.5);
        assertThat(stored.z()).isEqualTo(4.5);
        assertThat(stored.y()).isEqualTo(70);

        runMatch(rules(0, 0, 0, 30, true));
        assertThatThrownBy(() -> app.configureArena().setBanner(
                new BlockPos("world", 9, 9, 9),
                new BlockPos("world", 9, 8, 9)
        ))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("lobby");
    }

    @Test
    void countdownAbortsWhenATeamDropsBelowMinimum() {
        openReadyLobby();
        seatBothTeams();
        app.startMatchCountdown().execute(rules(3, 2, 10, 600, true), AttackerSpawnSanitizer.IDENTITY);
        MatchResult result = app.handlePlayerDisconnect().execute(attacker);
        assertThat(app.getMatchStatus().execute().mainPhase()).isEqualTo(MainPhase.LOBBY);
        assertThat(broadcasts(result)).contains("match-aborted");
    }

    @Test
    void landingKeepsPvpDisabledUntilPreparation() {
        runMatch(rules(0, 3, 2, 30, true));
        assertThat(app.getMatchStatus().execute().gamePhase()).isEqualTo(GamePhase.LANDING);
        assertThat(matches.load().orElseThrow().combatPvpAllowed()).isFalse();
        for (int i = 0; i < 2; i++) {
            app.tickMatch().execute();
        }
        assertThat(app.getMatchStatus().execute().gamePhase()).isEqualTo(GamePhase.LANDING);
        app.tickMatch().execute();
        assertThat(app.getMatchStatus().execute().gamePhase()).isEqualTo(GamePhase.PREPARATION);
        assertThat(matches.load().orElseThrow().combatPvpAllowed()).isTrue();
    }

    @Test
    void zeroDelaysSkipToAssaultImmediately() {
        MatchRules launch = rules(0, 0, 0, 30, true);
        app.createOrReset().execute(launch, readyArena());
        seatBothTeams();
        app.startMatchCountdown().execute(launch, AttackerSpawnSanitizer.IDENTITY);
        assertThat(app.getMatchStatus().execute().mainPhase()).isEqualTo(MainPhase.INGAME);
        assertThat(app.getMatchStatus().execute().gamePhase()).isEqualTo(GamePhase.ASSAULT);
        assertThat(app.getMatchStatus().execute().pvpEnabled()).isTrue();
    }

    private MatchRules rules(
            int startingCountdown,
            int preparationDelay,
            int assaultDelay,
            int maxDuration,
            boolean defendersWinOnTimeout
    ) {
        return rules(startingCountdown, preparationDelay, assaultDelay, maxDuration, defendersWinOnTimeout, false);
    }

    private MatchRules rules(
            int startingCountdown,
            int preparationDelay,
            int assaultDelay,
            int maxDuration,
            boolean defendersWinOnTimeout,
            boolean defenderHardcore
    ) {
        return new MatchRules(
                startingCountdown,
                preparationDelay,
                assaultDelay,
                maxDuration,
                1,
                1,
                defendersWinOnTimeout,
                defenderHardcore,
                180,
                40
        );
    }

    private ArenaConfig readyArena() {
        return new ArenaConfig(
                LocationPos.of("world", 0.5, 64, 0.5),
                LocationPos.of("world", 20.5, 90, 20.5),
                new ListAttackerSpawns(List.of(ATTACKER_SPAWN_A, ATTACKER_SPAWN_B)),
                BANNER,
                BANNER_SUPPORT
        );
    }

    private void openReadyLobby() {
        app.createOrReset().execute(rules(3, 2, 10, 600, true), readyArena());
    }

    private void seatBothTeams() {
        app.joinTeam().execute(defender, TeamId.DEFENDERS);
        app.joinTeam().execute(attacker, TeamId.ATTACKERS);
    }

    private void runMatch(MatchRules matchRules) {
        app.createOrReset().execute(matchRules, readyArena());
        seatBothTeams();
        app.startMatchCountdown().execute(matchRules, AttackerSpawnSanitizer.IDENTITY);
        if (matchRules.startingCountdownSeconds() > 0) {
            for (int i = 0; i < matchRules.startingCountdownSeconds(); i++) {
                app.tickMatch().execute();
            }
        }
    }

    private static java.util.List<String> broadcasts(MatchResult result) {
        return result.effects().stream()
                .filter(SideEffect.Broadcast.class::isInstance)
                .map(effect -> ((SideEffect.Broadcast) effect).messageKey())
                .toList();
    }

    private static java.util.List<String> messagesTo(MatchResult result, PlayerId playerId) {
        return result.effects().stream()
                .filter(SideEffect.MessagePlayer.class::isInstance)
                .map(SideEffect.MessagePlayer.class::cast)
                .filter(message -> message.playerId().equals(playerId))
                .map(SideEffect.MessagePlayer::messageKey)
                .toList();
    }

}