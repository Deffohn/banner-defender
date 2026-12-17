package fr.deffohn.bannerdefender.paper.bridge;

import fr.deffohn.bannerdefender.domain.model.BlockPos;
import fr.deffohn.bannerdefender.domain.model.LocationPos;
import fr.deffohn.bannerdefender.domain.spawn.TeleportLocationRules;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

public final class Locations {
    private Locations() {
    }

    public static Location toBukkit(LocationPos pos) {
        World world = Bukkit.getWorld(pos.world());
        if (world == null) {
            return null;
        }
        return new Location(world, pos.x(), pos.y(), pos.z(), pos.yaw(), pos.pitch());
    }

    public static LocationPos fromPlayer(Player player) {
        Location location = player.getLocation();
        return TeleportLocationRules.normalize(new LocationPos(
                location.getWorld().getName(),
                location.getX(),
                location.getY(),
                location.getZ(),
                location.getYaw(),
                location.getPitch()
        ));
    }

    public static BlockPos fromBlock(Block block) {
        return new BlockPos(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
    }
}
