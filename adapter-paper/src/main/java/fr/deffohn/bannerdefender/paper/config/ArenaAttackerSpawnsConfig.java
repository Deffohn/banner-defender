package fr.deffohn.bannerdefender.paper.config;

import fr.deffohn.bannerdefender.domain.model.LocationPos;
import fr.deffohn.bannerdefender.domain.spawn.AttackerSpawnRepartition;
import fr.deffohn.bannerdefender.domain.spawn.DonutAttackerSpawns;
import fr.deffohn.bannerdefender.domain.spawn.ListAttackerSpawns;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class ArenaAttackerSpawnsConfig {
    private ArenaAttackerSpawnsConfig() {
    }

    static AttackerSpawnRepartition read(FileConfiguration config, String basePath) {
        String mode = config.getString(basePath + ".mode", "list");
        if (mode.isBlank()) {
            LocationPos legacy = readLocation(config, basePath + ".legacy");
            if (legacy != null) {
                return new ListAttackerSpawns(List.of(legacy));
            }
            LocationPos single = readLocation(config, basePath);
            if (single != null) {
                return new ListAttackerSpawns(List.of(single));
            }
            return new ListAttackerSpawns(List.of());
        }
        if ("donut".equalsIgnoreCase(mode)) {
            String world = config.getString(basePath + ".donut.world", "");
            if (world == null || world.isBlank()) {
                return new ListAttackerSpawns(List.of());
            }
            return new DonutAttackerSpawns(
                    world,
                    config.getDouble(basePath + ".donut.center-x", 0),
                    config.getDouble(basePath + ".donut.center-z", 0),
                    config.getDouble(basePath + ".donut.surface-y", 64),
                    config.getInt(basePath + ".donut.min-radius", DonutAttackerSpawns.DEFAULT_MIN_RADIUS),
                    config.getInt(basePath + ".donut.max-radius", DonutAttackerSpawns.DEFAULT_MAX_RADIUS)
            );
        }
        return new ListAttackerSpawns(readListSpawns(config, basePath + ".list"));
    }

    static void write(FileConfiguration config, String basePath, AttackerSpawnRepartition repartition) {
        if (repartition instanceof DonutAttackerSpawns donut) {
            config.set(basePath + ".mode", "donut");
            config.set(basePath + ".donut.world", donut.world());
            config.set(basePath + ".donut.center-x", donut.centerX());
            config.set(basePath + ".donut.center-z", donut.centerZ());
            config.set(basePath + ".donut.surface-y", donut.surfaceY());
            config.set(basePath + ".donut.min-radius", donut.minRadius());
            config.set(basePath + ".donut.max-radius", donut.maxRadius());
            config.set(basePath + ".list", null);
            return;
        }
        if (repartition instanceof ListAttackerSpawns list) {
            config.set(basePath + ".mode", "list");
            config.set(basePath + ".donut", null);
            writeListSpawns(config, basePath + ".list", list.spawns());
        }
    }

    private static List<LocationPos> readListSpawns(FileConfiguration config, String listPath) {
        List<LocationPos> spawns = new ArrayList<>();
        if (config.isList(listPath)) {
            for (Map<?, ?> entry : config.getMapList(listPath)) {
                LocationPos spawn = readLocationFromMap(entry);
                if (spawn != null) {
                    spawns.add(spawn);
                }
            }
            return spawns;
        }
        if (config.isConfigurationSection(listPath)) {
            for (String key : config.getConfigurationSection(listPath).getKeys(false)) {
                LocationPos spawn = readLocation(config, listPath + "." + key);
                if (spawn != null) {
                    spawns.add(spawn);
                }
            }
        }
        return spawns;
    }

    private static void writeListSpawns(FileConfiguration config, String listPath, List<LocationPos> spawns) {
        List<Map<String, Object>> entries = new ArrayList<>(spawns.size());
        for (LocationPos spawn : spawns) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("world", spawn.world());
            entry.put("x", spawn.x());
            entry.put("y", spawn.y());
            entry.put("z", spawn.z());
            entry.put("yaw", spawn.yaw());
            entry.put("pitch", spawn.pitch());
            entries.add(entry);
        }
        config.set(listPath, entries);
    }

    private static LocationPos readLocationFromMap(Map<?, ?> map) {
        if (map == null) {
            return null;
        }
        Object worldValue = map.get("world");
        if (worldValue == null) {
            return null;
        }
        String world = worldValue.toString();
        if (world.isBlank()) {
            return null;
        }
        return new LocationPos(
                world,
                toDouble(map.get("x")),
                toDouble(map.get("y")),
                toDouble(map.get("z")),
                (float) toDouble(map.get("yaw")),
                (float) toDouble(map.get("pitch"))
        );
    }

    private static double toDouble(Object value) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        if (value == null) {
            return 0;
        }
        try {
            return Double.parseDouble(value.toString());
        } catch (NumberFormatException exception) {
            return 0;
        }
    }

    static LocationPos readLocation(FileConfiguration config, String path) {
        String world = config.getString(path + ".world", "");
        if (world == null || world.isBlank()) {
            return null;
        }
        return new LocationPos(
                world,
                config.getDouble(path + ".x"),
                config.getDouble(path + ".y"),
                config.getDouble(path + ".z"),
                (float) config.getDouble(path + ".yaw"),
                (float) config.getDouble(path + ".pitch")
        );
    }

    static void writeLocation(FileConfiguration config, String path, LocationPos pos) {
        config.set(path + ".world", pos.world());
        config.set(path + ".x", pos.x());
        config.set(path + ".y", pos.y());
        config.set(path + ".z", pos.z());
        config.set(path + ".yaw", pos.yaw());
        config.set(path + ".pitch", pos.pitch());
    }

    static void migrateLegacyAttackers(FileConfiguration config) {
        if (config.contains("arena.attackers.mode")) {
            return;
        }
        LocationPos legacy = readLocation(config, "arena.attackers");
        if (legacy == null) {
            config.set("arena.attackers.mode", "list");
            config.set("arena.attackers.donut.min-radius", DonutAttackerSpawns.DEFAULT_MIN_RADIUS);
            config.set("arena.attackers.donut.max-radius", DonutAttackerSpawns.DEFAULT_MAX_RADIUS);
            return;
        }
        config.set("arena.attackers.mode", "list");
        writeListSpawns(config, "arena.attackers.list", List.of(legacy));
        config.set("arena.attackers.world", null);
        config.set("arena.attackers.x", null);
        config.set("arena.attackers.y", null);
        config.set("arena.attackers.z", null);
        config.set("arena.attackers.yaw", null);
        config.set("arena.attackers.pitch", null);
    }
}