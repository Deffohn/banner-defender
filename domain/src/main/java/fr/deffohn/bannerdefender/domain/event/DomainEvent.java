package fr.deffohn.bannerdefender.domain.event;

import fr.deffohn.bannerdefender.domain.model.MainPhase;
import fr.deffohn.bannerdefender.domain.model.PlayerId;
import fr.deffohn.bannerdefender.domain.match.phase.GamePhase;
import fr.deffohn.bannerdefender.domain.match.team.TeamId;

public sealed interface DomainEvent
        permits DomainEvent.PhaseChanged,
        DomainEvent.MatchStarted,
        DomainEvent.BannerDestroyed,
        DomainEvent.PlayerEliminated,
        DomainEvent.PvpUnlocked {

    record PhaseChanged(
            MainPhase fromMain,
            MainPhase toMain,
            GamePhase fromGame,
            GamePhase toGame,
            long epochMillis
    ) implements DomainEvent {
    }

    record MatchStarted(long epochMillis) implements DomainEvent {
    }

    record BannerDestroyed(PlayerId breaker, long epochMillis) implements DomainEvent {
        /** {@code breaker} is null when the banner was removed without a direct player break. */
    }

    record PlayerEliminated(PlayerId playerId, TeamId team, long epochMillis) implements DomainEvent {
    }

    record PvpUnlocked(long epochMillis) implements DomainEvent {
    }
}
