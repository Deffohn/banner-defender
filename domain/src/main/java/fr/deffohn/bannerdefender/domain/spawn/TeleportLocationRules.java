package fr.deffohn.bannerdefender.domain.spawn;

import fr.deffohn.bannerdefender.domain.exception.DomainException;
import fr.deffohn.bannerdefender.domain.model.LocationPos;
import fr.deffohn.bannerdefender.domain.match.arena.ArenaConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class TeleportLocationRules {
    private TeleportLocationRules() {
    }

    public static LocationPos normalize(LocationPos location) {
        return new LocationPos(
                location.world(),
                blockCenter(location.x()),
                location.y(),
                blockCenter(location.z()),
                location.yaw(),
                location.pitch()
        );
    }

    public static void ensureDistinctBlockColumn(LocationPos candidate, List<LocationPos> existing) {
        LocationPos normalized = normalize(candidate);
        for (LocationPos spawn : existing) {
            if (sameBlockColumn(normalized, normalize(spawn))) {
                throw new DomainException("A spawn already exists on this block column (same X and Z)");
            }
        }
    }

    public static void ensureDistinctAmongArenaTeleports(
            LocationPos candidate,
            ArenaConfig arena,
            TeleportKind replacement
    ) {
        LocationPos normalized = normalize(Objects.requireNonNull(candidate, "candidate"));
        TeleportLocationRules.ensureDistinctBlockColumn(
                normalized,
                otherArenaTeleports(Objects.requireNonNull(arena, "arena"), replacement)
        );
    }

    public static List<LocationPos> otherArenaTeleports(ArenaConfig arena, TeleportKind replacement) {
        List<LocationPos> others = new ArrayList<>();
        if (replacement != TeleportKind.LOBBY) {
            arena.lobbySpawn().ifPresent(others::add);
        }
        if (replacement != TeleportKind.DEFENDERS) {
            arena.defenderSpawn().ifPresent(others::add);
        }
        if (replacement != TeleportKind.ATTACKER_LIST) {
            if (arena.attackerSpawns() instanceof ListAttackerSpawns list) {
                others.addAll(list.spawns());
            }
        }
        return others;
    }

    public enum TeleportKind {
        LOBBY,
        DEFENDERS,
        ATTACKER_LIST
    }

    public static boolean sameBlockColumn(LocationPos a, LocationPos b) {
        if (!a.world().equals(b.world())) {
            return false;
        }
        return blockIndex(a.x()) == blockIndex(b.x()) && blockIndex(a.z()) == blockIndex(b.z());
    }

    private static double blockCenter(double coordinate) {
        return blockIndex(coordinate) + 0.5;
    }

    private static int blockIndex(double coordinate) {
        return (int) Math.floor(coordinate + 1.0e-9);
    }
}