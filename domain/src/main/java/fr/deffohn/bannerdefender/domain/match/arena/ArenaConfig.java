package fr.deffohn.bannerdefender.domain.match.arena;

import fr.deffohn.bannerdefender.domain.exception.DomainException;
import fr.deffohn.bannerdefender.domain.model.BlockPos;
import fr.deffohn.bannerdefender.domain.model.LocationPos;
import fr.deffohn.bannerdefender.domain.spawn.AttackerSpawnRepartition;
import fr.deffohn.bannerdefender.domain.spawn.ListAttackerSpawns;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class ArenaConfig {
    private final LocationPos lobbySpawn;
    private final LocationPos defenderSpawn;
    private final AttackerSpawnRepartition attackerSpawns;
    private final BlockPos bannerPosition;
    private final BlockPos bannerSupportPosition;

    public ArenaConfig(
            LocationPos lobbySpawn,
            LocationPos defenderSpawn,
            AttackerSpawnRepartition attackerSpawns,
            BlockPos bannerPosition,
            BlockPos bannerSupportPosition
    ) {
        this.lobbySpawn = lobbySpawn;
        this.defenderSpawn = defenderSpawn;
        this.attackerSpawns = attackerSpawns == null ? new ListAttackerSpawns(List.of()) : attackerSpawns;
        this.bannerPosition = bannerPosition;
        this.bannerSupportPosition = bannerSupportPosition;
    }

    public static ArenaConfig empty() {
        return new ArenaConfig(null, null, new ListAttackerSpawns(List.of()), null, null);
    }

    public Optional<LocationPos> lobbySpawn() {
        return Optional.ofNullable(lobbySpawn);
    }

    public Optional<LocationPos> defenderSpawn() {
        return Optional.ofNullable(defenderSpawn);
    }

    public AttackerSpawnRepartition attackerSpawns() {
        return attackerSpawns;
    }

    public Optional<BlockPos> bannerPosition() {
        return Optional.ofNullable(bannerPosition);
    }

    public Optional<BlockPos> bannerSupportPosition() {
        return Optional.ofNullable(bannerSupportPosition);
    }

    public ArenaConfig withLobbySpawn(LocationPos pos) {
        return new ArenaConfig(pos, defenderSpawn, attackerSpawns, bannerPosition, bannerSupportPosition);
    }

    public ArenaConfig withDefenderSpawn(LocationPos pos) {
        return new ArenaConfig(lobbySpawn, pos, attackerSpawns, bannerPosition, bannerSupportPosition);
    }

    public ArenaConfig withAttackerSpawns(AttackerSpawnRepartition repartition) {
        return new ArenaConfig(lobbySpawn, defenderSpawn, repartition, bannerPosition, bannerSupportPosition);
    }

    public ArenaConfig withAddedAttackerListSpawn(LocationPos spawn) {
        if (!(attackerSpawns instanceof ListAttackerSpawns list)) {
            throw new DomainException(
                    "Attacker spawns use donut mode; set arena.attackers.mode to list in config"
            );
        }
        return withAttackerSpawns(list.withAdded(spawn));
    }

    public ArenaConfig withBanner(BlockPos banner, BlockPos support) {
        return new ArenaConfig(lobbySpawn, defenderSpawn, attackerSpawns, banner, support);
    }

    public boolean isReadyToStart() {
        return lobbySpawn != null
                && defenderSpawn != null
                && attackerSpawns.isConfigured()
                && bannerPosition != null
                && bannerSupportPosition != null;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ArenaConfig that)) {
            return false;
        }
        return Objects.equals(lobbySpawn, that.lobbySpawn)
                && Objects.equals(defenderSpawn, that.defenderSpawn)
                && Objects.equals(attackerSpawns, that.attackerSpawns)
                && Objects.equals(bannerPosition, that.bannerPosition)
                && Objects.equals(bannerSupportPosition, that.bannerSupportPosition);
    }

    @Override
    public int hashCode() {
        return Objects.hash(lobbySpawn, defenderSpawn, attackerSpawns, bannerPosition, bannerSupportPosition);
    }
}