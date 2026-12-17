package fr.deffohn.bannerdefender.domain.daytime;

import java.util.OptionalLong;

/**
 * How the arena world time and daylight cycle should look for the current match state.
 */
public record DayTimeDirective(boolean daylightCycleEnabled, OptionalLong setTimeTicks) {
    public static DayTimeDirective fixedNoon() {
        return new DayTimeDirective(false, OptionalLong.of(6000L));
    }

    public static DayTimeDirective beginInGameAtDawn() {
        return new DayTimeDirective(true, OptionalLong.of(0L));
    }

    public static DayTimeDirective naturalFlow() {
        return new DayTimeDirective(true, OptionalLong.empty());
    }

    public static DayTimeDirective freezeAtCurrent() {
        return new DayTimeDirective(false, OptionalLong.empty());
    }
}