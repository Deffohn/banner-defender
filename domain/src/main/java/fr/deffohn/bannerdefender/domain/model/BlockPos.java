package fr.deffohn.bannerdefender.domain.model;

import java.util.Objects;

public final class BlockPos {
    private final String world;
    private final int x;
    private final int y;
    private final int z;

    public BlockPos(String world, int x, int y, int z) {
        this.world = Objects.requireNonNull(world, "world");
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public String world() {
        return world;
    }

    public int x() {
        return x;
    }

    public int y() {
        return y;
    }

    public int z() {
        return z;
    }

    public boolean sameBlock(BlockPos other) {
        return world.equals(other.world) && x == other.x && y == other.y && z == other.z;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof BlockPos blockPos)) {
            return false;
        }
        return x == blockPos.x && y == blockPos.y && z == blockPos.z && world.equals(blockPos.world);
    }

    @Override
    public int hashCode() {
        return Objects.hash(world, x, y, z);
    }

    @Override
    public String toString() {
        return world + ":" + x + "," + y + "," + z;
    }
}
