package fr.deffohn.bannerdefender.application.usecase.combat;

import fr.deffohn.bannerdefender.application.service.MatchLookup;
import fr.deffohn.bannerdefender.domain.MatchResult;
import fr.deffohn.bannerdefender.domain.match.Match;
import fr.deffohn.bannerdefender.domain.model.PlayerId;
import fr.deffohn.bannerdefender.domain.port.MatchRepository;

import java.util.Optional;

public final class HandlePlayerDeath {
    private final MatchRepository matches;

    public HandlePlayerDeath(MatchRepository matches) {
        this.matches = matches;
    }

    public MatchResult execute(PlayerId playerId) {
        return execute(playerId, Optional.empty());
    }

    public MatchResult execute(PlayerId playerId, Optional<PlayerId> killer) {
        Match match = MatchLookup.require(matches);
        MatchResult result = match.handleDeath(playerId, killer);
        matches.save(match);
        return result;
    }
}
