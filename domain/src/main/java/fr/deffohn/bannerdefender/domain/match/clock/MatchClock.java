package fr.deffohn.bannerdefender.domain.match.clock;

public final class MatchClock {
    private int startingCountdownRemaining;
    private int landingRemaining;
    private int assaultCountdownRemaining;
    private int elapsedSeconds;
    private long startedAtEpochMillis;

    public int startingCountdownRemaining() {
        return startingCountdownRemaining;
    }

    public int landingRemaining() {
        return landingRemaining;
    }

    public int assaultCountdownRemaining() {
        return assaultCountdownRemaining;
    }

    public int elapsedSeconds() {
        return elapsedSeconds;
    }

    public long startedAtEpochMillis() {
        return startedAtEpochMillis;
    }

    public void setStartingCountdownRemaining(int startingCountdownRemaining) {
        this.startingCountdownRemaining = startingCountdownRemaining;
    }

    public void setLandingRemaining(int landingRemaining) {
        this.landingRemaining = landingRemaining;
    }

    public void setAssaultCountdownRemaining(int assaultCountdownRemaining) {
        this.assaultCountdownRemaining = assaultCountdownRemaining;
    }

    public void setElapsedSeconds(int elapsedSeconds) {
        this.elapsedSeconds = elapsedSeconds;
    }

    public void setStartedAtEpochMillis(long startedAtEpochMillis) {
        this.startedAtEpochMillis = startedAtEpochMillis;
    }

    public void reset() {
        startingCountdownRemaining = 0;
        landingRemaining = 0;
        assaultCountdownRemaining = 0;
        elapsedSeconds = 0;
        startedAtEpochMillis = 0L;
    }
}