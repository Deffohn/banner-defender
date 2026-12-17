package fr.deffohn.bannerdefender.paper.bridge;

import fr.deffohn.bannerdefender.domain.model.LocationPos;
import fr.deffohn.bannerdefender.domain.port.AttackerSpawnSanitizer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

public final class PaperAttackerSpawnSanitizer implements AttackerSpawnSanitizer {
    @Override
    public LocationPos sanitize(LocationPos planned) {
        World world = Bukkit.getWorld(planned.world());
        if (world == null) {
            return planned;
        }
        int blockX = (int) Math.floor(planned.x());
        int blockZ = (int) Math.floor(planned.z());
        int y = world.getHighestBlockYAt(blockX, blockZ);
        for (int attempt = 0; attempt < 24; attempt++) {
            int candidateY = y - attempt;
            if (candidateY < world.getMinHeight()) {
                break;
            }
            Block feet = world.getBlockAt(blockX, candidateY, blockZ);
            Block below = world.getBlockAt(blockX, candidateY - 1, blockZ);
            if (isWater(feet.getType()) || isWater(below.getType())) {
                continue;
            }
            if (!below.getType().isSolid()) {
                continue;
            }
            return new LocationPos(
                    planned.world(),
                    planned.x(),
                    candidateY + 1.0,
                    planned.z(),
                    planned.yaw(),
                    planned.pitch()
            );
        }
        return new LocationPos(
                planned.world(),
                planned.x(),
                y + 1.0,
                planned.z(),
                planned.yaw(),
                planned.pitch()
        );
    }

    private static boolean isWater(Material material) {
        String name = material.name();
        return name.contains("WATER") || material == Material.KELP || material == Material.SEAGRASS;
    }
}