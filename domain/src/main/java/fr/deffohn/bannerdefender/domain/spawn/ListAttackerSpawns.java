package fr.deffohn.bannerdefender.domain.spawn;

import fr.deffohn.bannerdefender.domain.model.LocationPos;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class ListAttackerSpawns implements AttackerSpawnRepartition {
    private final List<LocationPos> spawns;

    public ListAttackerSpawns(List<LocationPos> spawns) {
        this.spawns = List.copyOf(Objects.requireNonNull(spawns, "spawns"));
    }

    public List<LocationPos> spawns() {
        return spawns;
    }

    public ListAttackerSpawns withAdded(LocationPos spawn) {
        LocationPos normalized = TeleportLocationRules.normalize(Objects.requireNonNull(spawn, "spawn"));
        TeleportLocationRules.ensureDistinctBlockColumn(normalized, spawns);
        List<LocationPos> next = new ArrayList<>(spawns);
        next.add(normalized);
        return new ListAttackerSpawns(next);
    }

    @Override
    public boolean isConfigured() {
        return !spawns.isEmpty();
    }

    @Override
    public boolean hasEnoughSpawns(int attackerCount) {
        return attackerCount <= 0 || spawns.size() >= attackerCount;
    }

    @Override
    public List<LocationPos> planSpawns(int attackerCount) {
        if (!hasEnoughSpawns(attackerCount)) {
            throw new IllegalArgumentException("Not enough attacker spawn points");
        }
        return List.copyOf(spawns.subList(0, attackerCount));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ListAttackerSpawns that)) {
            return false;
        }
        return spawns.equals(that.spawns);
    }

    @Override
    public int hashCode() {
        return spawns.hashCode();
    }
}