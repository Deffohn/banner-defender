package fr.deffohn.bannerdefender.paper.config;

import fr.deffohn.bannerdefender.domain.model.BlockPos;
import fr.deffohn.bannerdefender.domain.model.LocationPos;
import fr.deffohn.bannerdefender.domain.match.arena.ArenaConfig;
import fr.deffohn.bannerdefender.domain.spawn.AttackerSpawnRepartition;
import fr.deffohn.bannerdefender.domain.spawn.ListAttackerSpawns;
import fr.deffohn.bannerdefender.domain.match.MatchRules;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.text.MessageFormat;
import java.util.List;

public final class PluginConfig {
    private final JavaPlugin plugin;

    public PluginConfig(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void ensureDefaults() {
        plugin.saveDefaultConfig();
        boolean updated = migrateLegacyConfigKeys();
        if (updated) {
            plugin.saveConfig();
        }
        plugin.reloadConfig();
    }

    public MatchRules rules() {
        FileConfiguration config = plugin.getConfig();
        return new MatchRules(
                config.getInt("starting-countdown-seconds", 10),
                config.getInt("preparation-delay-seconds", 45),
                config.getInt("assault-delay-seconds", 60),
                config.getInt("max-duration-seconds", 1800),
                config.getInt("min-defenders", 1),
                config.getInt("min-attackers", 1),
                config.getBoolean("defenders-win-on-timeout", true),
                config.getBoolean("defender-hardcore", true),
                config.getInt("defender-prevent-respawn-countdown", 180),
                config.getInt("starting-abort-online-percent", 40)
        );
    }

    public ArenaConfig arena() {
        return new ArenaConfig(
                readLocation("arena.lobby"),
                readLocation("arena.defenders"),
                ArenaAttackerSpawnsConfig.read(plugin.getConfig(), "arena.attackers"),
                readBlock("arena.banner"),
                readBlock("arena.banner-support")
        );
    }

    public void saveLobby(LocationPos pos) {
        writeLocation("arena.lobby", pos);
    }

    public void saveDefenders(LocationPos pos) {
        writeLocation("arena.defenders", pos);
    }

    public boolean attackerSpawnsUseListMode() {
        return "list".equalsIgnoreCase(plugin.getConfig().getString("arena.attackers.mode", "list"));
    }

    public String attackerSpawnMode() {
        return attackerSpawnsUseListMode() ? "list" : "donut";
    }

    public FileConfiguration rawConfig() {
        return plugin.getConfig();
    }

    public void addAttackerListSpawn(LocationPos pos) {
        if (!attackerSpawnsUseListMode()) {
            throw new fr.deffohn.bannerdefender.domain.exception.DomainException(
                    "Attacker spawns use donut mode in config; only list mode accepts /bd set attackers"
            );
        }
        AttackerSpawnRepartition current = ArenaAttackerSpawnsConfig.read(plugin.getConfig(), "arena.attackers");
        ListAttackerSpawns list = current instanceof ListAttackerSpawns existing
                ? existing
                : new ListAttackerSpawns(java.util.List.of());
        ArenaAttackerSpawnsConfig.write(plugin.getConfig(), "arena.attackers", list.withAdded(pos));
        plugin.saveConfig();
    }

    public void saveBanner(BlockPos banner, BlockPos support) {
        writeBlock("arena.banner", banner);
        writeBlock("arena.banner-support", support);
        plugin.saveConfig();
    }

    public String format(String key, List<Object> args) {
        return MessageFormat.format(rawMessage(key), args.toArray());
    }

    public String rawMessage(String key) {
        return plugin.getConfig().getString("messages." + key, key);
    }

    private boolean migrateLegacyConfigKeys() {
        boolean updated = false;
        if (!plugin.getConfig().contains("starting-countdown-seconds")
                && plugin.getConfig().contains("countdown-seconds")) {
            plugin.getConfig().set(
                    "starting-countdown-seconds",
                    plugin.getConfig().getInt("countdown-seconds")
            );
            updated = true;
        }
        if (!plugin.getConfig().contains("preparation-delay-seconds")) {
            int legacy = plugin.getConfig().getInt("pvp-delay-seconds", 45);
            plugin.getConfig().set("preparation-delay-seconds", legacy);
            updated = true;
        }
        if (!plugin.getConfig().contains("assault-delay-seconds")) {
            plugin.getConfig().set("assault-delay-seconds", 60);
            updated = true;
        }
        if (!plugin.getConfig().contains("defender-hardcore")) {
            plugin.getConfig().set("defender-hardcore", true);
            updated = true;
        }
        if (!plugin.getConfig().contains("defender-prevent-respawn-countdown")) {
            plugin.getConfig().set("defender-prevent-respawn-countdown", 180);
            updated = true;
        }
        if (!plugin.getConfig().contains("starting-abort-online-percent")) {
            plugin.getConfig().set("starting-abort-online-percent", 40);
            updated = true;
        }
        if (plugin.getConfig().contains("messages.player-reconnected")
                && !plugin.getConfig().contains("messages.player-reconnection")) {
            plugin.getConfig().set(
                    "messages.player-reconnection",
                    plugin.getConfig().getString("messages.player-reconnected")
            );
            plugin.getConfig().set("messages.player-reconnected", null);
            updated = true;
        }
        if (!plugin.getConfig().contains("arena.attackers.mode")) {
            ArenaAttackerSpawnsConfig.migrateLegacyAttackers(plugin.getConfig());
            updated = true;
        }
        if (!plugin.getConfig().contains("arena.banner-support.world")) {
            plugin.getConfig().set("arena.banner-support.world", "");
            plugin.getConfig().set("arena.banner-support.x", 0);
            plugin.getConfig().set("arena.banner-support.y", 64);
            plugin.getConfig().set("arena.banner-support.z", 0);
            updated = true;
        }
        return updated;
    }

    private LocationPos readLocation(String path) {
        String world = plugin.getConfig().getString(path + ".world", "");
        if (world == null || world.isBlank()) {
            return null;
        }
        return new LocationPos(
                world,
                plugin.getConfig().getDouble(path + ".x"),
                plugin.getConfig().getDouble(path + ".y"),
                plugin.getConfig().getDouble(path + ".z"),
                (float) plugin.getConfig().getDouble(path + ".yaw"),
                (float) plugin.getConfig().getDouble(path + ".pitch")
        );
    }

    private BlockPos readBlock(String path) {
        String world = plugin.getConfig().getString(path + ".world", "");
        if (world == null || world.isBlank()) {
            return null;
        }
        return new BlockPos(
                world,
                plugin.getConfig().getInt(path + ".x"),
                plugin.getConfig().getInt(path + ".y"),
                plugin.getConfig().getInt(path + ".z")
        );
    }

    private void writeLocation(String path, LocationPos pos) {
        plugin.getConfig().set(path + ".world", pos.world());
        plugin.getConfig().set(path + ".x", pos.x());
        plugin.getConfig().set(path + ".y", pos.y());
        plugin.getConfig().set(path + ".z", pos.z());
        plugin.getConfig().set(path + ".yaw", pos.yaw());
        plugin.getConfig().set(path + ".pitch", pos.pitch());
        plugin.saveConfig();
    }

    private void writeBlock(String path, BlockPos pos) {
        plugin.getConfig().set(path + ".world", pos.world());
        plugin.getConfig().set(path + ".x", pos.x());
        plugin.getConfig().set(path + ".y", pos.y());
        plugin.getConfig().set(path + ".z", pos.z());
    }
}