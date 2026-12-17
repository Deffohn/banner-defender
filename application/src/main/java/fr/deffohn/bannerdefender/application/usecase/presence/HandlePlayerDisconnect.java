package fr.deffohn.bannerdefender.application.usecase.presence;

import fr.deffohn.bannerdefender.application.service.MatchLookup;
import fr.deffohn.bannerdefender.domain.MatchResult;
import fr.deffohn.bannerdefender.domain.match.Match;
import fr.deffohn.bannerdefender.domain.model.PlayerId;
import fr.deffohn.bannerdefender.domain.port.MatchRepository;

public final class HandlePlayerDisconnect {
    private final MatchRepository matches;

    public HandlePlayerDisconnect(MatchRepository matches) {
        this.matches = matches;
    }

    public MatchResult execute(PlayerId playerId) {
        Match match = MatchLookup.require(matches);
        MatchResult result = match.disconnect(playerId);
        matches.save(match);
        return result;
    }
}
