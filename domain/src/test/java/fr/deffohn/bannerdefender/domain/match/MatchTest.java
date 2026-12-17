package fr.deffohn.bannerdefender.domain.match;

import fr.deffohn.bannerdefender.domain.BannerBreakResult;
import fr.deffohn.bannerdefender.domain.MatchResult;
import fr.deffohn.bannerdefender.domain.effect.SideEffect;
import fr.deffohn.bannerdefender.domain.event.DomainEvent;
import fr.deffohn.bannerdefender.domain.exception.DomainException;
import fr.deffohn.bannerdefender.domain.model.BlockPos;
import fr.deffohn.bannerdefender.domain.model.LocationPos;
import fr.deffohn.bannerdefender.domain.model.MainPhase;
import fr.deffohn.bannerdefender.domain.match.arena.ArenaConfig;
import fr.deffohn.bannerdefender.domain.match.phase.GamePhase;
import fr.deffohn.bannerdefender.domain.match.outcome.WinReason;
import fr.deffohn.bannerdefender.domain.match.outcome.Winner;
import fr.deffohn.bannerdefender.domain.match.team.Participant;
import fr.deffohn.bannerdefender.domain.match.team.TeamId;
import fr.deffohn.bannerdefender.domain.model.PlayerId;
import fr.deffohn.bannerdefender.domain.port.TimeProvider;
import fr.deffohn.bannerdefender.domain.spawn.ListAttackerSpawns;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MatchTest {
    private static final BlockPos BANNER = new BlockPos("world", 10, 80, 10);
    private static final BlockPos BANNER_SUPPORT = new BlockPos("world", 10, 79, 10);
    private static final BlockPos OTHER_BLOCK = new BlockPos("world", 1, 2, 3);

    private static final PlayerId DEFENDER = PlayerId.of(UUID.fromString("00000000-0000-0000-0000-000000000001"));
    private static final PlayerId ATTACKER = PlayerId.of(UUID.fromString("00000000-0000-0000-0000-000000000002"));
    private static final PlayerId LATE_JOINER = PlayerId.of(UUID.fromString("00000000-0000-0000-0000-000000000003"));

    private Match match;

    @BeforeEach
    void setUp() {
        match = Match.create(fastRules(), readyArena(), fixedTime());
        seatOnline(DEFENDER, TeamId.DEFENDERS);
        seatOnline(ATTACKER, TeamId.ATTACKERS);
    }

    @Test
    void startCountdownTeleportsDefendersThenStaggersAttackers() {
        MatchResult result = match.startCountdown();

        assertThat(match.mainPhase()).isEqualTo(MainPhase.STARTING);
        assertThat(result.effects()).noneMatch(SideEffect.StartingCountdownTitle.class::isInstance);
        assertThat(teleports(result)).hasSize(1);
        assertThat(teleportTargets(result).getFirst().y()).isEqualTo(90.0);
        assertThat(gameModes(result, SideEffect.GameMode.ADVENTURE)).contains(DEFENDER);

        MatchResult firstAttacker = match.tick();
        assertThat(teleports(firstAttacker)).hasSize(1);
        assertThat(teleports(firstAttacker).getFirst().playerId()).isEqualTo(ATTACKER);

        MatchResult secondTick = match.tick();
        assertThat(teleports(secondTick)).isEmpty();
        assertThat(secondTick.effects()).anyMatch(SideEffect.StartingCountdownTitle.class::isInstance);
    }

    @Test
    void tickStartingEmitsTitleEachSecond() {
        match.startCountdown();
        MatchResult tick = match.tick();
        assertThat(tick.effects()).anyMatch(SideEffect.StartingCountdownTitle.class::isInstance);
    }

    @Test
    void startingPhaseEnablesDamageImmunityAndProtectsObjectiveBlocks() {
        match.startCountdown();
        assertThat(match.startingDamageImmunity()).isTrue();
        assertThat(match.isProtectedObjectiveBlock(BANNER)).isTrue();
        assertThat(match.isProtectedObjectiveBlock(BANNER_SUPPORT)).isTrue();
        assertThat(match.isProtectedObjectiveBlock(OTHER_BLOCK)).isFalse();
    }

    @Test
    void defenderBannerBreakIsRejectedAsAttackersOnlyInAssault() {
        enterAssault();

        BannerBreakResult result = match.handleBannerBreak(DEFENDER, BANNER);
        assertThat(result.decision()).isEqualTo(BannerBreakResult.Decision.REJECTED);
        assertThat(messagesTo(result.result(), DEFENDER)).containsExactly("banner-attackers-only");
    }

    @Test
    void bannerBreakInLandingIsIgnoredUntilAssault() {
        enterInGameLanding();

        BannerBreakResult defenderTry = match.handleBannerBreak(DEFENDER, BANNER);
        assertThat(defenderTry.decision()).isEqualTo(BannerBreakResult.Decision.REJECTED);
        assertThat(messagesTo(defenderTry.result(), DEFENDER)).containsExactly("banner-attackers-only");

        BannerBreakResult attackerTry = match.handleBannerBreak(ATTACKER, BANNER);
        assertThat(attackerTry.decision()).isEqualTo(BannerBreakResult.Decision.REJECTED);
        assertThat(messagesTo(attackerTry.result(), ATTACKER)).containsExactly("banner-assault-locked");
    }

    @Test
    void forcedAttackerVictoryRejectsDefender() {
        enterInGameLanding();
        assertThatThrownBy(() -> match.forceVictory(Winner.ATTACKERS, Optional.of(DEFENDER)))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("attacker");
    }

    @Test
    void forcedAttackerVictoryRejectsUnknownPlayer() {
        enterInGameLanding();
        PlayerId stranger = PlayerId.of(UUID.fromString("00000000-0000-0000-0000-000000000099"));
        assertThatThrownBy(() -> match.forceVictory(Winner.ATTACKERS, Optional.of(stranger)))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("attacker");
    }

    @Test
    void setBannerStoresBannerAndSupportInArena() {
        BlockPos newBanner = new BlockPos("world", 20, 90, 20);
        BlockPos newSupport = new BlockPos("world", 20, 89, 20);
        match.setBanner(newBanner, newSupport);
        assertThat(match.arena().bannerPosition()).contains(newBanner);
        assertThat(match.arena().bannerSupportPosition()).contains(newSupport);
        assertThat(match.isProtectedObjectiveBlock(newSupport)).isFalse();
    }

    @Test
    void lobbyDisconnectUnassignsTeamWithoutBroadcast() {
        MatchResult result = match.disconnect(DEFENDER);
        assertThat(match.participant(DEFENDER).team()).isEqualTo(TeamId.SPECTATOR);
        assertThat(match.participant(DEFENDER).online()).isFalse();
        assertThat(result.effects()).anyMatch(SideEffect.UpdateScoreboard.class::isInstance);
        assertThat(broadcasts(result)).doesNotContain("player-left-team-broadcast");
    }

    @Test
    void forceVictoryEndsActiveMatch() {
        enterInGameLanding();
        MatchResult result = match.forceVictory(Winner.ATTACKERS, Optional.of(ATTACKER));
        assertThat(match.mainPhase()).isEqualTo(MainPhase.ENDINGGAME);
        assertThat(match.snapshot().winner()).isEqualTo(Winner.ATTACKERS);
        assertThat(match.snapshot().winReason()).isEqualTo(WinReason.FORCED_VICTORY);
        assertThat(result.effects()).anyMatch(SideEffect.AnnounceVictory.class::isInstance);
    }

    @Test
    void defenderDeathAppliesNoGhostCooldownWhenHardcoreDisabled() {
        enterInGameLanding();
        MatchResult result = match.handleDeath(DEFENDER);
        assertThat(match.participant(DEFENDER).alive()).isTrue();
        assertThat(match.participant(DEFENDER).noGhostDeathUntilEpochMillis()).isGreaterThan(fixedTime().epochMillis());
        assertThat(result.effects()).anyMatch(SideEffect.DeathAnnouncement.class::isInstance);
        assertThat(teleports(result)).hasSize(1);
        assertThat(teleports(result).getFirst().location()).isEqualTo(LocationPos.of("world", 0.5, 64, 0.5));
    }

    @Test
    void allDefendersEliminatedDoesNotEndMatchForAttackers() {
        Match hardcore = Match.create(new MatchRules(0, 0, 0, 60, 1, 1, true, true, 180, 40), readyArena(), fixedTime());
        seatOnlineOn(hardcore, DEFENDER, TeamId.DEFENDERS);
        seatOnlineOn(hardcore, ATTACKER, TeamId.ATTACKERS);
        hardcore.startCountdown();
        hardcore.handleDeath(DEFENDER);
        assertThat(hardcore.mainPhase()).isEqualTo(MainPhase.INGAME);
        assertThat(hardcore.winner()).isEqualTo(Winner.NONE);
        assertThat(hardcore.snapshot().aliveDefenders()).isZero();
    }

    @Test
    void defenderDeathHardcoreEliminatesAndTeleportsLobby() {
        Match hardcore = Match.create(new MatchRules(0, 0, 0, 60, 1, 1, true, true, 180, 40), readyArena(), fixedTime());
        seatOnlineOn(hardcore, DEFENDER, TeamId.DEFENDERS);
        seatOnlineOn(hardcore, ATTACKER, TeamId.ATTACKERS);
        hardcore.startCountdown();
        MatchResult result = hardcore.handleDeath(DEFENDER);
        assertThat(hardcore.participant(DEFENDER).alive()).isFalse();
        assertThat(hardcore.participant(DEFENDER).noGhostDeathUntilEpochMillis()).isZero();
        assertThat(result.events()).anyMatch(DomainEvent.PlayerEliminated.class::isInstance);
        assertThat(gameModes(result, SideEffect.GameMode.SPECTATOR)).contains(DEFENDER);
        assertThat(teleports(result).getFirst().location()).isEqualTo(LocationPos.of("world", 0.5, 64, 0.5));
    }

    @Test
    void attackerDeathStillEliminates() {
        enterInGameLanding();
        MatchResult result = match.handleDeath(ATTACKER);
        assertThat(match.participant(ATTACKER).alive()).isFalse();
        assertThat(result.events()).anyMatch(DomainEvent.PlayerEliminated.class::isInstance);
    }

    @Test
    void disconnectDuringInGameDoesNotEliminateCombatant() {
        enterInGameLanding();
        MatchResult result = match.disconnect(ATTACKER);
        assertThat(result.effects()).isEmpty();
        Participant seat = match.participant(ATTACKER);
        assertThat(seat.alive()).isTrue();
        assertThat(seat.online()).isFalse();
        assertThat(match.snapshot().aliveAttackers()).isEqualTo(1);
    }

    @Test
    void reconnectDuringInGameRestoresCombatTeam() {
        enterInGameLanding();
        match.disconnect(ATTACKER);
        MatchResult result = match.connect(ATTACKER);
        assertThat(match.participant(ATTACKER).online()).isTrue();
        assertThat(match.participant(ATTACKER).team()).isEqualTo(TeamId.ATTACKERS);
        assertThat(messagesTo(result, ATTACKER)).contains("player-reconnection");
        assertThat(gameModes(result, SideEffect.GameMode.SURVIVAL)).contains(ATTACKER);
        assertThat(teleports(result)).isEmpty();
    }

    @Test
    void disconnectDuringStartingAbortsWhenOnlinePercentBelowThreshold() {
        List<LocationPos> attackerSpawns = IntStream.range(0, 5)
                .mapToObj(index -> LocationPos.of("world", -30.5 + index, 64, -30.5))
                .toList();
        Match percentMatch = Match.create(
                new MatchRules(3, 5, 5, 600, 1, 1, true, false, 180, 40),
                new ArenaConfig(
                        LocationPos.of("world", 0.5, 64, 0.5),
                        LocationPos.of("world", 20.5, 90, 20.5),
                        new ListAttackerSpawns(attackerSpawns),
                        BANNER,
                        BANNER_SUPPORT
                ),
                fixedTime()
        );
        for (int index = 0; index < 5; index++) {
            PlayerId defender = PlayerId.of(UUID.fromString("00000000-0000-0000-0000-0000000000" + (10 + index)));
            seatOnlineOn(percentMatch, defender, TeamId.DEFENDERS);
        }
        for (int index = 0; index < 5; index++) {
            PlayerId attacker = PlayerId.of(UUID.fromString("00000000-0000-0000-0000-0000000000" + (20 + index)));
            seatOnlineOn(percentMatch, attacker, TeamId.ATTACKERS);
        }
        percentMatch.startCountdown();

        for (int index = 0; index < 3; index++) {
            PlayerId defender = PlayerId.of(UUID.fromString("00000000-0000-0000-0000-0000000000" + (10 + index)));
            MatchResult leave = percentMatch.disconnect(defender);
            assertThat(leave.effects()).isEmpty();
            assertThat(percentMatch.mainPhase()).isEqualTo(MainPhase.STARTING);
        }

        PlayerId fourth = PlayerId.of(UUID.fromString("00000000-0000-0000-0000-000000000013"));
        MatchResult abort = percentMatch.disconnect(fourth);
        assertThat(broadcasts(abort)).contains("match-aborted");
        assertThat(percentMatch.mainPhase()).isEqualTo(MainPhase.LOBBY);
    }

    @Test
    void defenderDeathSlainMessageUsesKillerPlaceholder() {
        enterInGameLanding();
        MatchResult result = match.handleDeath(DEFENDER, Optional.of(ATTACKER));
        SideEffect.DeathAnnouncement death = result.effects().stream()
                .filter(SideEffect.DeathAnnouncement.class::isInstance)
                .map(SideEffect.DeathAnnouncement.class::cast)
                .findFirst()
                .orElseThrow();
        assertThat(death.messageKey()).isEqualTo("player-death-slain");
        assertThat(death.args()).containsExactly(DEFENDER, ATTACKER);
    }

    @Test
    void disconnectDuringStartingAbortsOnlyWhenBelowOnlineMinimum() {
        PlayerId extraDefender = PlayerId.of(UUID.fromString("00000000-0000-0000-0000-000000000010"));
        seatOnlineOn(match, extraDefender, TeamId.DEFENDERS);
        match.startCountdown();

        MatchResult ok = match.disconnect(DEFENDER);
        assertThat(ok.effects()).isEmpty();
        assertThat(match.mainPhase()).isEqualTo(MainPhase.STARTING);
        assertThat(match.participant(DEFENDER).alive()).isTrue();

        MatchResult abort = match.disconnect(extraDefender);
        assertThat(broadcasts(abort)).contains("match-aborted");
        assertThat(match.mainPhase()).isEqualTo(MainPhase.LOBBY);
    }

    @Test
    void recoverFromServerRestartMarksEveryoneOfflineAndResumes() {
        enterInGameLanding();
        MatchResult result = match.recoverFromServerRestart();
        assertThat(match.participant(DEFENDER).online()).isFalse();
        assertThat(match.participant(ATTACKER).online()).isFalse();
        assertThat(match.matchPaused()).isTrue();
        assertThat(broadcasts(result)).contains("match-resumed", "match-paused");
        assertThat(result.effects()).anyMatch(SideEffect.UpdateScoreboard.class::isInstance);
    }

    @Test
    void pausedMatchDoesNotAdvanceTimers() {
        enterInGameLanding();
        int landingBefore = match.clock().landingRemaining();
        match.pauseMatch();
        match.tick();
        assertThat(match.clock().landingRemaining()).isEqualTo(landingBefore);
    }

    @Test
    void defenderRespawnCooldownExpiresWhileOfflineAndAppliesOnReconnect() {
        long[] now = {1_700_000_000_000L};
        MatchRules rules = new MatchRules(0, 0, 0, 600, 1, 1, true, false, 5, 40);
        Match timed = Match.create(rules, readyArena(), () -> now[0]);
        seatOnlineOn(timed, DEFENDER, TeamId.DEFENDERS);
        seatOnlineOn(timed, ATTACKER, TeamId.ATTACKERS);
        timed.startCountdown();
        while (timed.mainPhase() == MainPhase.STARTING) {
            timed.tick();
        }
        timed.handleDeath(DEFENDER);
        timed.disconnect(DEFENDER);
        now[0] += 6_000L;
        timed.tick();
        assertThat(timed.participant(DEFENDER).isNoGhostDeath(now[0])).isFalse();
        assertThat(timed.participant(DEFENDER).pendingActions()).hasSize(2);

        MatchResult reconnect = timed.connect(DEFENDER);
        assertThat(gameModes(reconnect, SideEffect.GameMode.SURVIVAL)).contains(DEFENDER);
        assertThat(teleports(reconnect).getFirst().location().y()).isEqualTo(90.0);
        assertThat(timed.participant(DEFENDER).pendingActions()).isEmpty();
    }

    @Test
    void recoverFromRestartQueuesTeamSpawnAppliedOnReconnect() {
        enterInGameLanding();
        match.disconnect(ATTACKER);
        match.recoverFromServerRestart();
        assertThat(match.participant(ATTACKER).pendingActions()).hasSize(1);

        MatchResult reconnect = match.connect(ATTACKER);
        assertThat(teleports(reconnect)).hasSize(1);
        assertThat(teleports(reconnect).getFirst().location()).isEqualTo(ATTACKER_SPAWN_A);
    }

    @Test
    void lateConnectDuringInGameBecomesSpectatorWithoutCombatTeam() {
        enterInGameLanding();
        match.connect(LATE_JOINER);

        Participant seat = match.participant(LATE_JOINER);
        assertThat(seat).isNotNull();
        assertThat(seat.team()).isEqualTo(TeamId.SPECTATOR);
        assertThat(seat.alive()).isFalse();
    }

    @Test
    void cannotStartWithoutBannerSupport() {
        Match incomplete = Match.create(fastRules(), arenaMissingSupport(), fixedTime());
        seatOnlineOn(incomplete, DEFENDER, TeamId.DEFENDERS);
        seatOnlineOn(incomplete, ATTACKER, TeamId.ATTACKERS);
        assertThatThrownBy(incomplete::startCountdown)
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("not ready");
    }

    private void enterInGameLanding() {
        match.startCountdown();
        while (match.mainPhase() == MainPhase.STARTING) {
            match.tick();
        }
        assertThat(match.mainPhase()).isEqualTo(MainPhase.INGAME);
        assertThat(match.gamePhase()).isEqualTo(GamePhase.LANDING);
    }

    private void enterAssault() {
        MatchRules rules = new MatchRules(0, 0, 0, 60, 1, 1, true, false, 180, 40);
        match = Match.create(rules, readyArena(), fixedTime());
        seatOnline(DEFENDER, TeamId.DEFENDERS);
        seatOnline(ATTACKER, TeamId.ATTACKERS);
        match.startCountdown();
        assertThat(match.gamePhase()).isEqualTo(GamePhase.ASSAULT);
    }

    private static MatchRules fastRules() {
        return new MatchRules(3, 5, 5, 600, 1, 1, true, false, 180, 40);
    }

    private static final LocationPos ATTACKER_SPAWN_A = LocationPos.of("world", -30.5, 64, -30.5);
    private static final LocationPos ATTACKER_SPAWN_B = LocationPos.of("world", -28.5, 64, -32.5);

    private static ArenaConfig readyArena() {
        return new ArenaConfig(
                LocationPos.of("world", 0.5, 64, 0.5),
                LocationPos.of("world", 20.5, 90, 20.5),
                new ListAttackerSpawns(List.of(ATTACKER_SPAWN_A, ATTACKER_SPAWN_B)),
                BANNER,
                BANNER_SUPPORT
        );
    }

    private static ArenaConfig arenaMissingSupport() {
        return new ArenaConfig(
                LocationPos.of("world", 0.5, 64, 0.5),
                LocationPos.of("world", 20.5, 90, 20.5),
                new ListAttackerSpawns(List.of(ATTACKER_SPAWN_A, ATTACKER_SPAWN_B)),
                BANNER,
                null
        );
    }

    private static TimeProvider fixedTime() {
        return () -> 1_700_000_000_000L;
    }

    private void seatOnline(PlayerId playerId, TeamId team) {
        seatOnlineOn(match, playerId, team);
    }

    private static void seatOnlineOn(Match target, PlayerId playerId, TeamId team) {
        target.connect(playerId);
        target.joinTeam(playerId, team);
    }

    private static List<SideEffect.Teleport> teleports(MatchResult result) {
        return result.effects().stream()
                .filter(SideEffect.Teleport.class::isInstance)
                .map(SideEffect.Teleport.class::cast)
                .toList();
    }

    private static List<LocationPos> teleportTargets(MatchResult result) {
        return teleports(result).stream().map(SideEffect.Teleport::location).toList();
    }

    private static List<PlayerId> gameModes(MatchResult result, SideEffect.GameMode mode) {
        return result.effects().stream()
                .filter(SideEffect.SetGameMode.class::isInstance)
                .map(SideEffect.SetGameMode.class::cast)
                .filter(effect -> effect.gameMode() == mode)
                .map(SideEffect.SetGameMode::playerId)
                .toList();
    }

    private static List<String> broadcasts(MatchResult result) {
        return result.effects().stream()
                .filter(SideEffect.Broadcast.class::isInstance)
                .map(effect -> ((SideEffect.Broadcast) effect).messageKey())
                .toList();
    }

    private static List<String> messagesTo(MatchResult result, PlayerId playerId) {
        return result.effects().stream()
                .filter(SideEffect.MessagePlayer.class::isInstance)
                .map(SideEffect.MessagePlayer.class::cast)
                .filter(message -> message.playerId().equals(playerId))
                .map(SideEffect.MessagePlayer::messageKey)
                .toList();
    }
}