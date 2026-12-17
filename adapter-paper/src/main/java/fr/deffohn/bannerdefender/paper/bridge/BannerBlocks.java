package fr.deffohn.bannerdefender.paper.bridge;

import fr.deffohn.bannerdefender.domain.model.BlockPos;
import fr.deffohn.bannerdefender.domain.match.Match;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;
import org.bukkit.block.data.Rotatable;

public final class BannerBlocks {
    private BannerBlocks() {
    }

    public record BannerPlacement(BlockPos banner, BlockPos support) {
    }

    public static BannerPlacement placementFromBannerBlock(Block bannerBlock) {
        if (!isBannerMaterial(bannerBlock.getType())) {
            throw new IllegalArgumentException("Target block is not a banner");
        }
        Block support = supportBlock(bannerBlock);
        return new BannerPlacement(Locations.fromBlock(bannerBlock), Locations.fromBlock(support));
    }

    public static boolean objectiveIntact(Match match) {
        if (match.mainPhase() != fr.deffohn.bannerdefender.domain.model.MainPhase.INGAME) {
            return true;
        }
        return objectivePlacedInWorld(match);
    }

    public static boolean objectivePlacedInWorld(Match match) {
        if (match.arena().bannerPosition().isEmpty() || match.arena().bannerSupportPosition().isEmpty()) {
            return false;
        }
        BlockPos banner = match.arena().bannerPosition().orElseThrow();
        BlockPos support = match.arena().bannerSupportPosition().orElseThrow();
        return bannerStillPresent(banner) && supportStillPresent(support);
    }

    public static boolean supportStillPresent(BlockPos supportPos) {
        Block block = blockAt(supportPos);
        return block != null && block.getType().isSolid();
    }

    public static boolean bannerStillPresent(BlockPos bannerPos) {
        Block block = blockAt(bannerPos);
        return block != null && isBannerMaterial(block.getType());
    }

    private static Block supportBlock(Block bannerBlock) {
        BlockData data = bannerBlock.getBlockData();
        if (data instanceof Rotatable rotatable) {
            return bannerBlock.getRelative(rotatable.getRotation().getOppositeFace());
        }
        if (data instanceof Directional directional) {
            return bannerBlock.getRelative(directional.getFacing().getOppositeFace());
        }
        return bannerBlock.getRelative(BlockFace.DOWN);
    }

    private static Block blockAt(BlockPos pos) {
        World world = Bukkit.getWorld(pos.world());
        if (world == null) {
            return null;
        }
        return world.getBlockAt(pos.x(), pos.y(), pos.z());
    }

    public static boolean isBannerMaterial(Material material) {
        if (material == null) {
            return false;
        }
        String name = material.name();
        return name.endsWith("_BANNER");
    }
}