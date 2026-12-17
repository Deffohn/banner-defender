package fr.deffohn.bannerdefender.domain.spawn;

import fr.deffohn.bannerdefender.domain.model.LocationPos;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class DonutAttackerSpawns implements AttackerSpawnRepartition {
    public static final int DEFAULT_MIN_RADIUS = 250;
    public static final int DEFAULT_MAX_RADIUS = 1250;

    private final String world;
    private final double centerX;
    private final double centerZ;
    private final double surfaceY;
    private final int minRadius;
    private final int maxRadius;

    public DonutAttackerSpawns(
            String world,
            double centerX,
            double centerZ,
            double surfaceY,
            int minRadius,
            int maxRadius
    ) {
        if (minRadius < 0 || maxRadius < minRadius) {
            throw new IllegalArgumentException("Invalid donut radii");
        }
        this.world = Objects.requireNonNull(world, "world");
        this.centerX = centerX;
        this.centerZ = centerZ;
        this.surfaceY = surfaceY;
        this.minRadius = minRadius;
        this.maxRadius = maxRadius;
    }

    public static DonutAttackerSpawns defaults(String world, double surfaceY) {
        return new DonutAttackerSpawns(
                world,
                0,
                0,
                surfaceY,
                DEFAULT_MIN_RADIUS,
                DEFAULT_MAX_RADIUS
        );
    }

    public String world() {
        return world;
    }

    public double centerX() {
        return centerX;
    }

    public double centerZ() {
        return centerZ;
    }

    public double surfaceY() {
        return surfaceY;
    }

    public int minRadius() {
        return minRadius;
    }

    public int maxRadius() {
        return maxRadius;
    }

    @Override
    public boolean isConfigured() {
        return world != null && !world.isBlank();
    }

    @Override
    public boolean hasEnoughSpawns(int attackerCount) {
        return attackerCount >= 0 && isConfigured();
    }

    @Override
    public List<LocationPos> planSpawns(int attackerCount) {
        if (attackerCount <= 0) {
            return List.of();
        }
        if (!isConfigured()) {
            throw new IllegalStateException("Donut attacker spawns are not configured");
        }
        List<LocationPos> planned = new ArrayList<>(attackerCount);
        double span = maxRadius - minRadius;
        for (int index = 0; index < attackerCount; index++) {
            double angle = (Math.PI * 2.0 * (index + 0.5)) / attackerCount;
            double radiusMix = radiusMix(index, attackerCount);
            double radius = minRadius + span * radiusMix;
            double x = centerX + radius * Math.cos(angle);
            double z = centerZ + radius * Math.sin(angle);
            planned.add(new LocationPos(world, x, surfaceY, z, 0f, 0f));
        }
        return List.copyOf(planned);
    }

    /**
     * Spreads attackers across radii within the annulus (not a single ring).
     */
    public static double radiusMix(int index, int count) {
        double golden = (index * 0.6180339887498949) % 1.0;
        double lane = count <= 1 ? 0.5 : (double) index / (count - 1);
        return (golden * 0.55) + (lane * 0.45);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof DonutAttackerSpawns that)) {
            return false;
        }
        return Double.compare(that.centerX, centerX) == 0
                && Double.compare(that.centerZ, centerZ) == 0
                && Double.compare(that.surfaceY, surfaceY) == 0
                && minRadius == that.minRadius
                && maxRadius == that.maxRadius
                && world.equals(that.world);
    }

    @Override
    public int hashCode() {
        return Objects.hash(world, centerX, centerZ, surfaceY, minRadius, maxRadius);
    }
}