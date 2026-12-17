package fr.deffohn.bannerdefender.domain.match.outcome;

import fr.deffohn.bannerdefender.domain.match.team.TeamId;

import java.util.Optional;

public enum Winner {
    DEFENDERS,
    ATTACKERS,
    NONE;

    public static Winner fromTeam(TeamId teamId) {
        return switch (teamId) {
            case DEFENDERS -> DEFENDERS;
            case ATTACKERS -> ATTACKERS;
            case SPECTATOR -> NONE;
        };
    }

    public Optional<TeamId> asTeam() {
        return switch (this) {
            case DEFENDERS -> Optional.of(TeamId.DEFENDERS);
            case ATTACKERS -> Optional.of(TeamId.ATTACKERS);
            case NONE -> Optional.empty();
        };
    }
}
