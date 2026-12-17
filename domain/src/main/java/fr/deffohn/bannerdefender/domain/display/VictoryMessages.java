package fr.deffohn.bannerdefender.domain.display;

import fr.deffohn.bannerdefender.domain.model.PlayerId;
import fr.deffohn.bannerdefender.domain.match.outcome.WinReason;
import fr.deffohn.bannerdefender.domain.match.outcome.Winner;

import java.util.Optional;

public final class VictoryMessages {
    private VictoryMessages() {
    }

    public static VictoryMessage forOutcome(Winner winner, WinReason reason, Optional<PlayerId> individual) {
        return switch (reason) {
            case BANNER_DESTROYED -> attackerSoloBannerVictory(individual);
            case ALL_ATTACKERS_DEAD -> VictoryMessage.of(
                    "victory-title-defenders-survived",
                    "victory-chat-all-attackers-dead"
            );
            case TIME_EXPIRED -> winner == Winner.DEFENDERS
                    ? VictoryMessage.of("victory-title-defenders-time", "victory-chat-defenders-time")
                    : VictoryMessage.of("victory-title-time-expired", "victory-chat-time-expired");
            case FORCED_VICTORY -> forcedVictory(winner, individual);
            case FORCE_STOPPED -> VictoryMessage.of("victory-title-stopped", "victory-chat-stopped");
            case NONE -> VictoryMessage.of("victory-title-ended", "match-ended");
        };
    }

    private static VictoryMessage attackerSoloBannerVictory(Optional<PlayerId> victor) {
        if (victor.isPresent()) {
            return VictoryMessage.of(
                    "victory-title-attacker-solo",
                    "victory-chat-attacker-banner",
                    victor.get()
            );
        }
        return VictoryMessage.of(
                "victory-title-attacker-solo-unknown",
                "victory-chat-attacker-banner-unknown"
        );
    }

    private static VictoryMessage forcedVictory(Winner winner, Optional<PlayerId> individual) {
        if (winner == Winner.ATTACKERS && individual.isPresent()) {
            return VictoryMessage.of(
                    "victory-title-attacker-solo",
                    "victory-chat-attacker-forced",
                    individual.get()
            );
        }
        if (winner == Winner.DEFENDERS) {
            return VictoryMessage.of("victory-title-defenders-survived", "victory-chat-forced-defenders");
        }
        return VictoryMessage.of("victory-title-forced", "match-forced-victory", winner.name());
    }
}