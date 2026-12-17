package fr.deffohn.bannerdefender.application.usecase.lifecycle;

import fr.deffohn.bannerdefender.application.service.MatchLookup;
import fr.deffohn.bannerdefender.domain.MatchResult;
import fr.deffohn.bannerdefender.domain.match.Match;
import fr.deffohn.bannerdefender.domain.port.MatchRepository;

public final class UnpauseMatch {
    private final MatchRepository matches;

    public UnpauseMatch(MatchRepository matches) {
        this.matches = matches;
    }

    public MatchResult execute() {
        Match match = MatchLookup.require(matches);
        MatchResult result = match.unpauseMatch();
        matches.save(match);
        return result;
    }
}