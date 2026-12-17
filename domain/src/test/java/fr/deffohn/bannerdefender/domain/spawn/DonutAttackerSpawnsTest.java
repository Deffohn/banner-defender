package fr.deffohn.bannerdefender.domain.spawn;

import fr.deffohn.bannerdefender.domain.model.LocationPos;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class DonutAttackerSpawnsTest {
    private static final DonutAttackerSpawns DONUT = new DonutAttackerSpawns(
            "world",
            100,
            -50,
            72,
            100,
            500
    );

    @Test
    void isConfiguredWhenWorldIsSet() {
        assertThat(DONUT.isConfigured()).isTrue();
        assertThat(new DonutAttackerSpawns("", 0, 0, 64, 10, 20).isConfigured()).isFalse();
    }

    @Test
    void hasEnoughSpawnsForAnyNonNegativeCount() {
        assertThat(DONUT.hasEnoughSpawns(0)).isTrue();
        assertThat(DONUT.hasEnoughSpawns(12)).isTrue();
    }

    @Test
    void planSpawnsReturnsEmptyForZeroAttackers() {
        assertThat(DONUT.planSpawns(0)).isEmpty();
    }

    @Test
    void planSpawnsThrowsWhenNotConfigured() {
        DonutAttackerSpawns missing = new DonutAttackerSpawns(" ", 0, 0, 64, 10, 20);
        assertThatThrownBy(() -> missing.planSpawns(1))
                .isInstanceOf(IllegalStateException.class);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 5, 8, 16})
    void plannedSpawnsStayInsideAnnulusAndUseConfiguredWorldAndSurfaceY(int attackers) {
        List<LocationPos> planned = DONUT.planSpawns(attackers);
        assertThat(planned).hasSize(attackers);
        Set<String> positions = new HashSet<>();
        for (LocationPos spawn : planned) {
            assertThat(spawn.world()).isEqualTo("world");
            assertThat(spawn.y()).isEqualTo(72);
            double dx = spawn.x() - 100;
            double dz = spawn.z() - (-50);
            double distance = Math.sqrt(dx * dx + dz * dz);
            assertThat(distance).isBetween(100.0, 500.0);
            assertThat(positions.add(roundKey(spawn))).isTrue();
        }
    }

    @Test
    void anglesSpreadAttackersAroundTheDonut() {
        List<LocationPos> three = DONUT.planSpawns(3);
        double a0 = angle(three.get(0));
        double a1 = angle(three.get(1));
        double a2 = angle(three.get(2));
        assertThat(normalize(a1 - a0)).isCloseTo(Math.PI * 2 / 3, within(0.15));
        assertThat(normalize(a2 - a1)).isCloseTo(Math.PI * 2 / 3, within(0.15));
    }

    @Test
    void radiusMixSpreadsValuesAcrossZeroAndOne() {
        assertThat(DonutAttackerSpawns.radiusMix(0, 8)).isBetween(0.0, 1.0);
        assertThat(DonutAttackerSpawns.radiusMix(7, 8)).isBetween(0.0, 1.0);
        double first = DonutAttackerSpawns.radiusMix(0, 16);
        double last = DonutAttackerSpawns.radiusMix(15, 16);
        assertThat(first).isNotEqualTo(last);
    }

    @Test
    void largerTeamsIncreaseRadialSpread() {
        List<LocationPos> few = DONUT.planSpawns(2);
        List<LocationPos> many = DONUT.planSpawns(10);
        double fewSpread = radius(few.get(1)) - radius(few.get(0));
        double manySpread = maxRadius(many) - minRadius(many);
        assertThat(manySpread).isGreaterThan(Math.abs(fewSpread));
    }

    private static double angle(LocationPos spawn) {
        return Math.atan2(spawn.z() - (-50), spawn.x() - 100);
    }

    private static double normalize(double radians) {
        double value = radians;
        while (value < 0) {
            value += Math.PI * 2;
        }
        while (value >= Math.PI * 2) {
            value -= Math.PI * 2;
        }
        return value;
    }

    private static double radius(LocationPos spawn) {
        double dx = spawn.x() - 100;
        double dz = spawn.z() - (-50);
        return Math.sqrt(dx * dx + dz * dz);
    }

    private static double minRadius(List<LocationPos> spawns) {
        return spawns.stream().mapToDouble(DonutAttackerSpawnsTest::radius).min().orElse(0);
    }

    private static double maxRadius(List<LocationPos> spawns) {
        return spawns.stream().mapToDouble(DonutAttackerSpawnsTest::radius).max().orElse(0);
    }

    private static String roundKey(LocationPos spawn) {
        return String.format("%.1f,%.1f", spawn.x(), spawn.z());
    }
}