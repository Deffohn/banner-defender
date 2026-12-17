package fr.deffohn.bannerdefender.application.usecase.lifecycle;

import fr.deffohn.bannerdefender.application.service.MatchLookup;
import fr.deffohn.bannerdefender.domain.MatchResult;
import fr.deffohn.bannerdefender.domain.match.Match;
import fr.deffohn.bannerdefender.domain.model.PlayerId;
import fr.deffohn.bannerdefender.domain.match.outcome.Winner;
import fr.deffohn.bannerdefender.domain.port.MatchRepository;

import java.util.Optional;

public final class ForceMatchVictory {
    private final MatchRepository matches;

    public ForceMatchVictory(MatchRepository matches) {
        this.matches = matches;
    }

    public MatchResult execute(Winner winner) {
        return execute(winner, Optional.empty());
    }

    public MatchResult execute(Winner winner, Optional<PlayerId> individual) {
        Match match = MatchLookup.require(matches);
        MatchResult result = match.forceVictory(winner, individual);
        matches.save(match);
        return result;
    }
}