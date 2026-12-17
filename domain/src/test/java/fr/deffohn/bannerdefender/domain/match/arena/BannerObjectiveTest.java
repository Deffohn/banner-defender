package fr.deffohn.bannerdefender.domain.match.arena;

import fr.deffohn.bannerdefender.domain.model.BlockPos;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BannerObjectiveTest {
    private static final BlockPos BANNER = new BlockPos("world", 5, 70, 5);
    private static final BlockPos SUPPORT = new BlockPos("world", 5, 69, 5);
    private static final BlockPos OTHER = new BlockPos("world", 0, 0, 0);

    @Test
    void isBannerBlockMatchesOnlyBannerCoordinates() {
        BannerObjective objective = new BannerObjective(BANNER, SUPPORT);
        assertThat(objective.isBannerBlock(BANNER)).isTrue();
        assertThat(objective.isBannerBlock(SUPPORT)).isFalse();
        assertThat(objective.isBannerBlock(OTHER)).isFalse();
    }

    @Test
    void isProtectedBlockIncludesBannerAndSupport() {
        BannerObjective objective = new BannerObjective(BANNER, SUPPORT);
        assertThat(objective.isProtectedBlock(BANNER)).isTrue();
        assertThat(objective.isProtectedBlock(SUPPORT)).isTrue();
        assertThat(objective.isProtectedBlock(OTHER)).isFalse();
    }

    @Test
    void markDestroyedIsIdempotentForState() {
        BannerObjective objective = new BannerObjective(BANNER, SUPPORT);
        assertThat(objective.destroyed()).isFalse();
        objective.markDestroyed();
        assertThat(objective.destroyed()).isTrue();
        objective.reset();
        assertThat(objective.destroyed()).isFalse();
    }
}