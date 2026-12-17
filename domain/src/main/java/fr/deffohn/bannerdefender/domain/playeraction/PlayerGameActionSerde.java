package fr.deffohn.bannerdefender.domain.playeraction;

import fr.deffohn.bannerdefender.domain.effect.SideEffect;
import fr.deffohn.bannerdefender.domain.model.LocationPos;
import fr.deffohn.bannerdefender.domain.model.PlayerId;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class PlayerGameActionSerde {
    private PlayerGameActionSerde() {
    }

    public static Map<String, Object> toMap(PlayerGameAction action) {
        Map<String, Object> map = new LinkedHashMap<>();
        switch (action) {
            case PlayerGameAction.Teleport teleport -> {
                map.put("type", "teleport");
                map.putAll(locationFields(teleport.location()));
            }
            case PlayerGameAction.SetGameMode mode -> {
                map.put("type", "game-mode");
                map.put("mode", mode.mode().name());
            }
            case PlayerGameAction.ClearInventory ignored -> map.put("type", "clear-inventory");
            case PlayerGameAction.ReplenishVitals ignored -> map.put("type", "replenish-vitals");
            case PlayerGameAction.ShowMessage message -> {
                map.put("type", "message");
                map.put("key", message.messageKey());
                map.put("args", serializeArgs(message.args()));
            }
        }
        return map;
    }

    public static PlayerGameAction fromMap(Map<?, ?> raw) {
        Objects.requireNonNull(raw, "raw");
        String type = String.valueOf(raw.get("type"));
        return switch (type) {
            case "teleport" -> new PlayerGameAction.Teleport(locationFrom(raw));
            case "game-mode" -> new PlayerGameAction.SetGameMode(
                    SideEffect.GameMode.valueOf(String.valueOf(raw.get("mode")))
            );
            case "clear-inventory" -> new PlayerGameAction.ClearInventory();
            case "replenish-vitals" -> new PlayerGameAction.ReplenishVitals();
            case "message" -> new PlayerGameAction.ShowMessage(
                    String.valueOf(raw.get("key")),
                    deserializeArgs(raw.get("args"))
            );
            default -> throw new IllegalArgumentException("Unknown pending action type: " + type);
        };
    }

    private static List<Object> serializeArgs(List<Object> args) {
        List<Object> serialized = new ArrayList<>(args.size());
        for (Object arg : args) {
            if (arg instanceof PlayerId playerId) {
                serialized.add(Map.of("player-id", playerId.value().toString()));
            } else {
                serialized.add(arg);
            }
        }
        return serialized;
    }

    @SuppressWarnings("unchecked")
    private static List<Object> deserializeArgs(Object value) {
        if (!(value instanceof List<?> list)) {
            return List.of();
        }
        List<Object> args = new ArrayList<>(list.size());
        for (Object entry : list) {
            if (entry instanceof Map<?, ?> map && map.containsKey("player-id")) {
                args.add(PlayerId.of(java.util.UUID.fromString(String.valueOf(map.get("player-id")))));
            } else {
                args.add(entry);
            }
        }
        return List.copyOf(args);
    }

    private static Map<String, Object> locationFields(LocationPos pos) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("world", pos.world());
        fields.put("x", pos.x());
        fields.put("y", pos.y());
        fields.put("z", pos.z());
        fields.put("yaw", pos.yaw());
        fields.put("pitch", pos.pitch());
        return fields;
    }

    private static LocationPos locationFrom(Map<?, ?> raw) {
        return new LocationPos(
                String.valueOf(raw.get("world")),
                toDouble(raw.get("x")),
                toDouble(raw.get("y")),
                toDouble(raw.get("z")),
                (float) toDouble(raw.get("yaw")),
                (float) toDouble(raw.get("pitch"))
        );
    }

    private static double toDouble(Object value) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        if (value == null) {
            return 0;
        }
        return Double.parseDouble(value.toString());
    }
}