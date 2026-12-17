package fr.deffohn.bannerdefender.domain.match.arena;

import fr.deffohn.bannerdefender.domain.model.BlockPos;
import fr.deffohn.bannerdefender.domain.model.LocationPos;
import fr.deffohn.bannerdefender.domain.spawn.ListAttackerSpawns;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ArenaConfigTest {
    private static final BlockPos BANNER = new BlockPos("world", 1, 80, 1);
    private static final BlockPos SUPPORT = new BlockPos("world", 1, 79, 1);

    @Test
    void emptyArenaIsNotReady() {
        assertThat(ArenaConfig.empty().isReadyToStart()).isFalse();
    }

    @Test
    void arenaWithoutBannerSupportIsNotReady() {
        ArenaConfig incomplete = new ArenaConfig(
                LocationPos.of("world", 0, 64, 0),
                LocationPos.of("world", 10, 64, 10),
                new ListAttackerSpawns(List.of(LocationPos.of("world", -10, 64, -10))),
                BANNER,
                null
        );
        assertThat(incomplete.isReadyToStart()).isFalse();
    }

    @Test
    void completeArenaIsReady() {
        ArenaConfig ready = new ArenaConfig(
                LocationPos.of("world", 0, 64, 0),
                LocationPos.of("world", 10, 64, 10),
                new ListAttackerSpawns(List.of(LocationPos.of("world", -10, 64, -10))),
                BANNER,
                SUPPORT
        );
        assertThat(ready.isReadyToStart()).isTrue();
    }

    @Test
    void withBannerStoresBannerAndSupport() {
        ArenaConfig base = ArenaConfig.empty().withLobbySpawn(LocationPos.of("world", 0, 64, 0));
        ArenaConfig withBanner = base.withBanner(BANNER, SUPPORT);
        assertThat(withBanner.bannerPosition()).contains(BANNER);
        assertThat(withBanner.bannerSupportPosition()).contains(SUPPORT);
    }
}