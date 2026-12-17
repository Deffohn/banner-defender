package fr.deffohn.bannerdefender.domain.match.arena;

import fr.deffohn.bannerdefender.domain.model.BlockPos;

import java.util.Optional;

public final class BannerObjective {
    private final BlockPos bannerBlock;
    private final BlockPos supportBlock;
    private boolean destroyed;

    public BannerObjective(BlockPos bannerBlock, BlockPos supportBlock) {
        this.bannerBlock = bannerBlock;
        this.supportBlock = supportBlock;
    }

    public Optional<BlockPos> bannerBlock() {
        return Optional.ofNullable(bannerBlock);
    }

    public Optional<BlockPos> supportBlock() {
        return Optional.ofNullable(supportBlock);
    }

    public boolean destroyed() {
        return destroyed;
    }

    public boolean isBannerBlock(BlockPos broken) {
        return bannerBlock != null && bannerBlock.sameBlock(broken);
    }

    public boolean isProtectedBlock(BlockPos broken) {
        return isBannerBlock(broken) || (supportBlock != null && supportBlock.sameBlock(broken));
    }

    /** @deprecated semantic alias for {@link #isBannerBlock} */
    public boolean matches(BlockPos broken) {
        return isBannerBlock(broken);
    }

    public void markDestroyed() {
        this.destroyed = true;
    }

    public void reset() {
        this.destroyed = false;
    }
}