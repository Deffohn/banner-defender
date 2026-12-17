package fr.deffohn.bannerdefender.application.usecase.persistence;

import fr.deffohn.bannerdefender.domain.match.Match;
import fr.deffohn.bannerdefender.domain.port.MatchRepository;

public final class FinalizeMatchPersistence {
    private final MatchRepository matches;

    public FinalizeMatchPersistence(MatchRepository matches) {
        this.matches = matches;
    }

    public void execute() {
        Match match = matches.load().orElse(null);
        if (match == null) {
            return;
        }
        match.markAllOffline();
        matches.save(match);
    }
}