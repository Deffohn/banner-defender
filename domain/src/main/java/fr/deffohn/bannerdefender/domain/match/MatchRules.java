package fr.deffohn.bannerdefender.domain.match;

public final class MatchRules {
    private final int startingCountdownSeconds;
    private final int preparationDelaySeconds;
    private final int assaultDelaySeconds;
    private final int maxDurationSeconds;
    private final int minDefenders;
    private final int minAttackers;
    private final boolean defendersWinOnTimeout;
    private final boolean defenderHardcore;
    private final int defenderPreventRespawnCountdownSeconds;
    private final int startingAbortOnlinePercent;

    public MatchRules(
            int startingCountdownSeconds,
            int preparationDelaySeconds,
            int assaultDelaySeconds,
            int maxDurationSeconds,
            int minDefenders,
            int minAttackers,
            boolean defendersWinOnTimeout,
            boolean defenderHardcore,
            int defenderPreventRespawnCountdownSeconds,
            int startingAbortOnlinePercent
    ) {
        if (startingCountdownSeconds < 0
                || preparationDelaySeconds < 0
                || assaultDelaySeconds < 0
                || maxDurationSeconds < 0
                || defenderPreventRespawnCountdownSeconds < 0) {
            throw new IllegalArgumentException("Durations must be non-negative");
        }
        if (minDefenders < 1 || minAttackers < 1) {
            throw new IllegalArgumentException("Minimum team sizes must be at least 1");
        }
        if (startingAbortOnlinePercent < 1 || startingAbortOnlinePercent > 100) {
            throw new IllegalArgumentException("startingAbortOnlinePercent must be between 1 and 100");
        }
        this.startingCountdownSeconds = startingCountdownSeconds;
        this.preparationDelaySeconds = preparationDelaySeconds;
        this.assaultDelaySeconds = assaultDelaySeconds;
        this.maxDurationSeconds = maxDurationSeconds;
        this.minDefenders = minDefenders;
        this.minAttackers = minAttackers;
        this.defendersWinOnTimeout = defendersWinOnTimeout;
        this.defenderHardcore = defenderHardcore;
        this.defenderPreventRespawnCountdownSeconds = defenderPreventRespawnCountdownSeconds;
        this.startingAbortOnlinePercent = startingAbortOnlinePercent;
    }

    public static MatchRules defaults() {
        return new MatchRules(10, 45, 60, 1800, 1, 1, true, true, 180, 40);
    }

    public int startingCountdownSeconds() {
        return startingCountdownSeconds;
    }

    public int preparationDelaySeconds() {
        return preparationDelaySeconds;
    }

    public int assaultDelaySeconds() {
        return assaultDelaySeconds;
    }

    public int maxDurationSeconds() {
        return maxDurationSeconds;
    }

    public int minDefenders() {
        return minDefenders;
    }

    public int minAttackers() {
        return minAttackers;
    }

    public boolean defendersWinOnTimeout() {
        return defendersWinOnTimeout;
    }

    public boolean defenderHardcore() {
        return defenderHardcore;
    }

    public int defenderPreventRespawnCountdownSeconds() {
        return defenderPreventRespawnCountdownSeconds;
    }

    public int startingAbortOnlinePercent() {
        return startingAbortOnlinePercent;
    }
}