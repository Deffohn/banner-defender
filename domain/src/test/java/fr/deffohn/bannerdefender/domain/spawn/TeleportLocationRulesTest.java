package fr.deffohn.bannerdefender.domain.spawn;

import fr.deffohn.bannerdefender.domain.exception.DomainException;
import fr.deffohn.bannerdefender.domain.model.BlockPos;
import fr.deffohn.bannerdefender.domain.model.LocationPos;
import fr.deffohn.bannerdefender.domain.match.arena.ArenaConfig;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TeleportLocationRulesTest {
    @Test
    void normalizeSnapsHorizontalCoordinatesToBlockCenter() {
        LocationPos raw = LocationPos.of("world", 31.357, 64, 10.1);
        LocationPos normalized = TeleportLocationRules.normalize(raw);
        assertThat(normalized.x()).isEqualTo(31.5);
        assertThat(normalized.z()).isEqualTo(10.5);
        assertThat(normalized.y()).isEqualTo(64);
    }

    @Test
    void rejectsDuplicateBlockColumnRegardlessOfY() {
        ListAttackerSpawns spawns = new ListAttackerSpawns(List.of(
                LocationPos.of("world", 1.5, 65, 1.5)
        ));
        assertThatThrownBy(() -> spawns.withAdded(LocationPos.of("world", 1.2, 90, 1.8)))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("block column");
    }

    @Test
    void arenaLobbyRejectsDefenderColumn() {
        ArenaConfig arena = new ArenaConfig(
                LocationPos.of("world", 0.5, 64, 0.5),
                LocationPos.of("world", 10.5, 70, 10.5),
                new ListAttackerSpawns(List.of()),
                new BlockPos("world", 0, 64, 0),
                new BlockPos("world", 0, 63, 0)
        );
        assertThatThrownBy(() -> TeleportLocationRules.ensureDistinctAmongArenaTeleports(
                LocationPos.of("world", 10.1, 64, 10.9),
                arena,
                TeleportLocationRules.TeleportKind.LOBBY
        )).isInstanceOf(DomainException.class);
    }
}