package fr.deffohn.bannerdefender.domain.match.state;

import fr.deffohn.bannerdefender.domain.match.outcome.WinReason;
import fr.deffohn.bannerdefender.domain.match.outcome.Winner;
import fr.deffohn.bannerdefender.domain.match.phase.GamePhase;
import fr.deffohn.bannerdefender.domain.model.MainPhase;
import fr.deffohn.bannerdefender.domain.model.PlayerId;

public record MatchSnapshot(
        MainPhase mainPhase,
        GamePhase gamePhase,
        int startingCountdownRemaining,
        int landingRemaining,
        int assaultCountdownRemaining,
        int elapsedSeconds,
        int maxDurationSeconds,
        long startedAtEpochMillis,
        boolean pvpEnabled,
        int aliveDefenders,
        int aliveAttackers,
        boolean arenaReady,
        boolean matchPaused,
        Winner winner,
        WinReason winReason,
        PlayerId individualVictor
) {
}