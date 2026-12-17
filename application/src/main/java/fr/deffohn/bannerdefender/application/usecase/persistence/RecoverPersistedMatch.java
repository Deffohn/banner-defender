package fr.deffohn.bannerdefender.application.usecase.persistence;

import fr.deffohn.bannerdefender.application.service.MatchLookup;
import fr.deffohn.bannerdefender.domain.MatchResult;
import fr.deffohn.bannerdefender.domain.match.Match;
import fr.deffohn.bannerdefender.domain.port.MatchRepository;

public final class RecoverPersistedMatch {
    private final MatchRepository matches;

    public RecoverPersistedMatch(MatchRepository matches) {
        this.matches = matches;
    }

    public MatchResult execute() {
        Match match = MatchLookup.require(matches);
        MatchResult result = match.recoverFromServerRestart();
        matches.save(match);
        return result;
    }
}