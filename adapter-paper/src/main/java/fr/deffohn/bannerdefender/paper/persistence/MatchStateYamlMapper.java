package fr.deffohn.bannerdefender.paper.persistence;

import fr.deffohn.bannerdefender.domain.model.LocationPos;
import fr.deffohn.bannerdefender.domain.spawn.AttackerPlacementState;
import fr.deffohn.bannerdefender.domain.match.phase.GamePhase;
import fr.deffohn.bannerdefender.domain.match.state.InGamePersistedState;
import fr.deffohn.bannerdefender.domain.match.clock.MatchClockState;
import fr.deffohn.bannerdefender.domain.match.MatchRules;
import fr.deffohn.bannerdefender.domain.match.team.ParticipantState;
import fr.deffohn.bannerdefender.domain.match.team.TeamId;
import fr.deffohn.bannerdefender.domain.playeraction.PlayerGameAction;
import fr.deffohn.bannerdefender.domain.playeraction.PlayerGameActionSerde;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

final class MatchStateYamlMapper {
    private MatchStateYamlMapper() {
    }

    static void write(InGamePersistedState state, Path file) {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("rules.starting-countdown-seconds", state.rules().startingCountdownSeconds());
        yaml.set("rules.preparation-delay-seconds", state.rules().preparationDelaySeconds());
        yaml.set("rules.assault-delay-seconds", state.rules().assaultDelaySeconds());
        yaml.set("rules.max-duration-seconds", state.rules().maxDurationSeconds());
        yaml.set("rules.min-defenders", state.rules().minDefenders());
        yaml.set("rules.min-attackers", state.rules().minAttackers());
        yaml.set("rules.defenders-win-on-timeout", state.rules().defendersWinOnTimeout());
        yaml.set("rules.defender-hardcore", state.rules().defenderHardcore());
        yaml.set("rules.defender-prevent-respawn-countdown", state.rules().defenderPreventRespawnCountdownSeconds());
        yaml.set("rules.starting-abort-online-percent", state.rules().startingAbortOnlinePercent());
        yaml.set("game-phase", state.gamePhase().name());
        yaml.set("clock.landing-remaining", state.clock().landingRemaining());
        yaml.set("clock.assault-countdown-remaining", state.clock().assaultCountdownRemaining());
        yaml.set("clock.elapsed-seconds", state.clock().elapsedSeconds());
        yaml.set("clock.started-at-epoch-millis", state.clock().startedAtEpochMillis());
        yaml.set("pvp-enabled", state.pvpEnabled());
        yaml.set("match-paused", state.matchPaused());
        yaml.set("participants", participantList(state.participants()));
        yaml.set("attacker-spawn-assignments", placementList(state.attackerSpawnAssignments()));
        try {
            Files.createDirectories(file.getParent());
            yaml.save(file.toFile());
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to write match state to " + file, exception);
        }
    }

    static Optional<InGamePersistedState> tryRead(Path file) {
        if (!Files.isRegularFile(file)) {
            return Optional.empty();
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file.toFile());
        if (yaml.contains("main-phase")) {
            return Optional.empty();
        }
        if (!yaml.contains("game-phase")) {
            return Optional.empty();
        }
        GamePhase gamePhase;
        try {
            gamePhase = GamePhase.valueOf(yaml.getString("game-phase"));
        } catch (IllegalArgumentException | NullPointerException exception) {
            return Optional.empty();
        }
        MatchRules rules = new MatchRules(
                yaml.getInt("rules.starting-countdown-seconds"),
                yaml.getInt("rules.preparation-delay-seconds"),
                yaml.getInt("rules.assault-delay-seconds"),
                yaml.getInt("rules.max-duration-seconds"),
                yaml.getInt("rules.min-defenders"),
                yaml.getInt("rules.min-attackers"),
                yaml.getBoolean("rules.defenders-win-on-timeout"),
                yaml.getBoolean("rules.defender-hardcore", true),
                yaml.getInt("rules.defender-prevent-respawn-countdown", 180),
                yaml.getInt("rules.starting-abort-online-percent", 40)
        );
        MatchClockState clock = new MatchClockState(
                0,
                yaml.getInt("clock.landing-remaining"),
                yaml.getInt("clock.assault-countdown-remaining"),
                yaml.getInt("clock.elapsed-seconds"),
                yaml.getLong("clock.started-at-epoch-millis")
        );
        return Optional.of(new InGamePersistedState(
                rules,
                gamePhase,
                clock,
                yaml.getBoolean("pvp-enabled"),
                yaml.getBoolean("match-paused"),
                readParticipants(yaml),
                readPlacements(yaml)
        ));
    }

    static void delete(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException ignored) {
            // Best effort
        }
    }

    private static List<Map<String, Object>> participantList(List<ParticipantState> participants) {
        List<Map<String, Object>> list = new ArrayList<>(participants.size());
        for (ParticipantState participant : participants) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("id", participant.playerId().toString());
            entry.put("team", participant.team().name());
            entry.put("alive", participant.alive());
            entry.put("no-ghost-death-until", participant.noGhostDeathUntilEpochMillis());
            if (!participant.pendingActions().isEmpty()) {
                entry.put("pending-actions", pendingActionList(participant.pendingActions()));
            }
            list.add(entry);
        }
        return list;
    }

    private static List<Map<String, Object>> placementList(List<AttackerPlacementState> placements) {
        List<Map<String, Object>> list = new ArrayList<>(placements.size());
        for (AttackerPlacementState placement : placements) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("id", placement.playerId().toString());
            entry.put("location", locationMap(placement.location()));
            list.add(entry);
        }
        return list;
    }

    private static Map<String, Object> locationMap(LocationPos pos) {
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("world", pos.world());
        entry.put("x", pos.x());
        entry.put("y", pos.y());
        entry.put("z", pos.z());
        entry.put("yaw", pos.yaw());
        entry.put("pitch", pos.pitch());
        return entry;
    }

    private static List<ParticipantState> readParticipants(YamlConfiguration yaml) {
        List<ParticipantState> participants = new ArrayList<>();
        if (yaml.isList("participants")) {
            for (Map<?, ?> map : yaml.getMapList("participants")) {
                participants.add(participantFromMap(map));
            }
            return participants;
        }
        if (yaml.isConfigurationSection("participants")) {
            for (String key : yaml.getConfigurationSection("participants").getKeys(false)) {
                String base = "participants." + key;
                participants.add(new ParticipantState(
                        UUID.fromString(yaml.getString(base + ".id")),
                        TeamId.valueOf(yaml.getString(base + ".team")),
                        yaml.getBoolean(base + ".alive"),
                        false,
                        yaml.getLong(base + ".no-ghost-death-until", 0L),
                        readPendingActions(yaml, base + ".pending-actions")
                ));
            }
        }
        return participants;
    }

    private static ParticipantState participantFromMap(Map<?, ?> map) {
        return new ParticipantState(
                UUID.fromString(String.valueOf(map.get("id"))),
                TeamId.valueOf(String.valueOf(map.get("team"))),
                Boolean.TRUE.equals(map.get("alive")),
                false,
                toLong(map.get("no-ghost-death-until")),
                readPendingActionsFromList(map.get("pending-actions"))
        );
    }

    private static List<Map<String, Object>> pendingActionList(List<PlayerGameAction> actions) {
        List<Map<String, Object>> list = new ArrayList<>(actions.size());
        for (PlayerGameAction action : actions) {
            list.add(PlayerGameActionSerde.toMap(action));
        }
        return list;
    }

    private static List<PlayerGameAction> readPendingActions(YamlConfiguration yaml, String path) {
        if (!yaml.isList(path)) {
            return List.of();
        }
        return readPendingActionsFromList(yaml.getList(path));
    }

    @SuppressWarnings("unchecked")
    private static List<PlayerGameAction> readPendingActionsFromList(Object value) {
        if (!(value instanceof List<?> list)) {
            return List.of();
        }
        List<PlayerGameAction> actions = new ArrayList<>(list.size());
        for (Object entry : list) {
            if (entry instanceof Map<?, ?> map) {
                actions.add(PlayerGameActionSerde.fromMap(map));
            }
        }
        return List.copyOf(actions);
    }

    private static List<AttackerPlacementState> readPlacements(YamlConfiguration yaml) {
        List<AttackerPlacementState> placements = new ArrayList<>();
        if (yaml.isList("attacker-spawn-assignments")) {
            for (Map<?, ?> map : yaml.getMapList("attacker-spawn-assignments")) {
                Object id = map.get("id");
                Object location = map.get("location");
                if (!(location instanceof Map<?, ?> locationMap) || id == null) {
                    continue;
                }
                LocationPos pos = locationFromMap(locationMap);
                if (pos == null) {
                    continue;
                }
                placements.add(new AttackerPlacementState(UUID.fromString(id.toString()), pos));
            }
            return placements;
        }
        if (yaml.isConfigurationSection("attacker-spawn-assignments")) {
            for (String key : yaml.getConfigurationSection("attacker-spawn-assignments").getKeys(false)) {
                String base = "attacker-spawn-assignments." + key;
                LocationPos location = readLegacyLocation(yaml, base + ".location");
                if (location == null) {
                    continue;
                }
                placements.add(new AttackerPlacementState(UUID.fromString(yaml.getString(base + ".id")), location));
            }
        }
        return placements;
    }

    private static LocationPos locationFromMap(Map<?, ?> map) {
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

    private static LocationPos readLegacyLocation(YamlConfiguration yaml, String path) {
        String world = yaml.getString(path + ".world", "");
        if (world == null || world.isBlank()) {
            return null;
        }
        return new LocationPos(
                world,
                yaml.getDouble(path + ".x"),
                yaml.getDouble(path + ".y"),
                yaml.getDouble(path + ".z"),
                (float) yaml.getDouble(path + ".yaw"),
                (float) yaml.getDouble(path + ".pitch")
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

    private static long toLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value == null) {
            return 0L;
        }
        try {
            return Long.parseLong(value.toString());
        } catch (NumberFormatException exception) {
            return 0L;
        }
    }
}