package fr.deffohn.bannerdefender.domain.match.state;

import fr.deffohn.bannerdefender.domain.match.Match;
import fr.deffohn.bannerdefender.domain.match.MatchRules;
import fr.deffohn.bannerdefender.domain.match.arena.ArenaConfig;
import fr.deffohn.bannerdefender.domain.match.phase.GamePhase;
import fr.deffohn.bannerdefender.domain.match.state.InGamePersistedState;
import fr.deffohn.bannerdefender.domain.match.team.TeamId;
import fr.deffohn.bannerdefender.domain.model.BlockPos;
import fr.deffohn.bannerdefender.domain.model.LocationPos;
import fr.deffohn.bannerdefender.domain.model.MainPhase;
import fr.deffohn.bannerdefender.domain.spawn.ListAttackerSpawns;
import fr.deffohn.bannerdefender.domain.model.PlayerId;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class MatchStateTest {
    @Test
    void capturePersistedStateEmptyOutsideInGame() {
        MatchRules rules = new MatchRules(5, 10, 15, 600, 1, 1, true, true, 180, 40);
        ArenaConfig arena = readyArena();
        PlayerId defender = PlayerId.of(UUID.randomUUID());
        PlayerId attacker = PlayerId.of(UUID.randomUUID());
        Match match = Match.create(rules, arena, () -> 42L);
        match.connect(defender);
        match.connect(attacker);
        match.joinTeam(defender, TeamId.DEFENDERS);
        match.joinTeam(attacker, TeamId.ATTACKERS);
        match.startCountdown();

        assertThat(match.capturePersistedState()).isEmpty();
    }

    @Test
    void captureAndRestoreInGameRoundTripKeepsProgress() {
        MatchRules rules = new MatchRules(0, 5, 5, 600, 1, 1, true, true, 180, 40);
        ArenaConfig arenaOnDisk = readyArena();
        PlayerId defender = PlayerId.of(UUID.randomUUID());
        PlayerId attacker = PlayerId.of(UUID.randomUUID());
        Match original = Match.create(rules, arenaOnDisk, () -> 42L);
        original.connect(defender);
        original.connect(attacker);
        original.joinTeam(defender, TeamId.DEFENDERS);
        original.joinTeam(attacker, TeamId.ATTACKERS);
        original.startCountdown();
        while (original.mainPhase() == MainPhase.STARTING) {
            original.tick();
        }

        InGamePersistedState snapshot = original.capturePersistedState().orElseThrow();
        ArenaConfig layoutFromConfig = new ArenaConfig(
                LocationPos.of("world", 1, 65, 1),
                arenaOnDisk.defenderSpawn().orElseThrow(),
                new ListAttackerSpawns(List.of(LocationPos.of("world", -20, 64, -20))),
                arenaOnDisk.bannerPosition().orElseThrow(),
                arenaOnDisk.bannerSupportPosition().orElseThrow()
        );
        Match restored = Match.restoreInGame(snapshot, layoutFromConfig, () -> 99L);

        assertThat(restored.mainPhase()).isEqualTo(MainPhase.INGAME);
        assertThat(restored.gamePhase()).isEqualTo(GamePhase.LANDING);
        assertThat(restored.arena().lobbySpawn().orElseThrow().x()).isEqualTo(1);
        assertThat(restored.participant(defender).team()).isEqualTo(TeamId.DEFENDERS);
        assertThat(restored.participant(defender).alive()).isTrue();
        assertThat(restored.participant(defender).online()).isFalse();
        assertThat(restored.rules().defenderHardcore()).isTrue();
    }

    private static ArenaConfig readyArena() {
        return new ArenaConfig(
                LocationPos.of("world", 0, 64, 0),
                LocationPos.of("world", 10, 80, 10),
                new ListAttackerSpawns(List.of(
                        LocationPos.of("world", -10, 64, -10),
                        LocationPos.of("world", -8, 64, -8)
                )),
                new BlockPos("world", 5, 70, 5),
                new BlockPos("world", 5, 69, 5)
        );
    }
}