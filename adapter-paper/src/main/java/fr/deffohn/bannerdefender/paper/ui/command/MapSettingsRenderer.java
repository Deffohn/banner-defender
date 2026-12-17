package fr.deffohn.bannerdefender.paper.ui.command;

import fr.deffohn.bannerdefender.domain.model.BlockPos;
import fr.deffohn.bannerdefender.domain.model.LocationPos;
import fr.deffohn.bannerdefender.domain.match.arena.ArenaConfig;
import fr.deffohn.bannerdefender.domain.match.Match;
import fr.deffohn.bannerdefender.domain.spawn.DonutAttackerSpawns;
import fr.deffohn.bannerdefender.domain.spawn.ListAttackerSpawns;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;
import fr.deffohn.bannerdefender.paper.config.PluginConfig;
import org.bukkit.configuration.file.FileConfiguration;

public final class MapSettingsRenderer {
    private MapSettingsRenderer() {
    }

    public static void send(CommandSender sender, Match match, PluginConfig config) {
        ArenaConfig arena = match.arena();
        sender.sendMessage(Component.text("Map settings", NamedTextColor.GOLD));
        sender.sendMessage(locationLine("Lobby", arena.lobbySpawn().orElse(null)));
        sender.sendMessage(locationLine("Defenders", arena.defenderSpawn().orElse(null)));
        sender.sendMessage(blockLine("Banner", arena.bannerPosition().orElse(null)));
        sender.sendMessage(blockLine("Banner support", arena.bannerSupportPosition().orElse(null)));
        sender.sendMessage(Component.text("Attackers: " + config.attackerSpawnMode(), NamedTextColor.GRAY));
        if (arena.attackerSpawns() instanceof ListAttackerSpawns list) {
            int index = 0;
            for (LocationPos spawn : list.spawns()) {
                sender.sendMessage(Component.text("  #" + (++index) + " ", NamedTextColor.DARK_GRAY)
                        .append(formatLocation(spawn)));
            }
            if (list.spawns().isEmpty()) {
                sender.sendMessage(Component.text("  (no list entries)", NamedTextColor.RED));
            }
        } else if (arena.attackerSpawns() instanceof DonutAttackerSpawns donut) {
            sender.sendMessage(Component.text(
                    "  world=" + donut.world()
                            + " center=(" + donut.centerX() + "," + donut.centerZ() + ")"
                            + " surface-y=" + donut.surfaceY()
                            + " radius " + donut.minRadius() + "–" + donut.maxRadius(),
                    NamedTextColor.WHITE
            ));
        }
        FileConfiguration yaml = config.rawConfig();
        if (config.attackerSpawnMode().equals("donut")) {
            donutConfigFallback(sender, yaml);
        }
    }

    private static void donutConfigFallback(CommandSender sender, FileConfiguration yaml) {
        String path = "arena.attackers.donut.";
        sender.sendMessage(Component.text("Config donut:", NamedTextColor.DARK_GRAY));
        sender.sendMessage(Component.text(
                "  world=" + yaml.getString(path + "world", "")
                        + " center=(" + yaml.getDouble(path + "center-x") + "," + yaml.getDouble(path + "center-z") + ")"
                        + " surface-y=" + yaml.getInt(path + "surface-y"),
                NamedTextColor.WHITE
        ));
    }

    private static Component locationLine(String label, LocationPos pos) {
        Component header = Component.text(label + ": ", NamedTextColor.GRAY);
        if (pos == null) {
            return header.append(Component.text("not set", NamedTextColor.RED));
        }
        return header.append(formatLocation(pos));
    }

    private static Component blockLine(String label, BlockPos pos) {
        Component header = Component.text(label + ": ", NamedTextColor.GRAY);
        if (pos == null) {
            return header.append(Component.text("not set", NamedTextColor.RED));
        }
        return header.append(Component.text(
                pos.world() + " @ " + pos.x() + ", " + pos.y() + ", " + pos.z(),
                NamedTextColor.WHITE
        ));
    }

    private static Component formatLocation(LocationPos pos) {
        return Component.text(
                pos.world() + " @ "
                        + trim(pos.x()) + ", " + trim(pos.y()) + ", " + trim(pos.z())
                        + " yaw=" + trim(pos.yaw()) + " pitch=" + trim(pos.pitch()),
                NamedTextColor.WHITE
        );
    }

    private static String trim(double value) {
        if (Math.abs(value - Math.rint(value)) < 1.0e-6) {
            return String.valueOf((long) Math.rint(value));
        }
        return String.valueOf(value);
    }
}