package fr.deffohn.bannerdefender.domain.model;

import java.util.Objects;

public final class LocationPos {
    private final String world;
    private final double x;
    private final double y;
    private final double z;
    private final float yaw;
    private final float pitch;

    public LocationPos(String world, double x, double y, double z, float yaw, float pitch) {
        this.world = Objects.requireNonNull(world, "world");
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
    }

    public static LocationPos of(String world, double x, double y, double z) {
        return new LocationPos(world, x, y, z, 0f, 0f);
    }

    public BlockPos toBlockPos() {
        return new BlockPos(world, (int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z));
    }

    public String world() {
        return world;
    }

    public double x() {
        return x;
    }

    public double y() {
        return y;
    }

    public double z() {
        return z;
    }

    public float yaw() {
        return yaw;
    }

    public float pitch() {
        return pitch;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof LocationPos that)) {
            return false;
        }
        return Double.compare(that.x, x) == 0
                && Double.compare(that.y, y) == 0
                && Double.compare(that.z, z) == 0
                && Float.compare(that.yaw, yaw) == 0
                && Float.compare(that.pitch, pitch) == 0
                && world.equals(that.world);
    }

    @Override
    public int hashCode() {
        return Objects.hash(world, x, y, z, yaw, pitch);
    }
}
