package fr.deffohn.bannerdefender.domain.match.clock;

public record MatchClockState(
        int startingCountdownRemaining,
        int landingRemaining,
        int assaultCountdownRemaining,
        int elapsedSeconds,
        long startedAtEpochMillis
) {
    public static MatchClockState from(MatchClock clock) {
        return new MatchClockState(
                clock.startingCountdownRemaining(),
                clock.landingRemaining(),
                clock.assaultCountdownRemaining(),
                clock.elapsedSeconds(),
                clock.startedAtEpochMillis()
        );
    }

    public void applyTo(MatchClock clock) {
        clock.setStartingCountdownRemaining(startingCountdownRemaining);
        clock.setLandingRemaining(landingRemaining);
        clock.setAssaultCountdownRemaining(assaultCountdownRemaining);
        clock.setElapsedSeconds(elapsedSeconds);
        clock.setStartedAtEpochMillis(startedAtEpochMillis);
    }
}