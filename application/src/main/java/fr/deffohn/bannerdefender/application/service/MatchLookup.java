package fr.deffohn.bannerdefender.application.service;

import fr.deffohn.bannerdefender.domain.exception.NoActiveMatchException;
import fr.deffohn.bannerdefender.domain.match.Match;
import fr.deffohn.bannerdefender.domain.port.MatchRepository;

public final class MatchLookup {
    private MatchLookup() {
    }

    public static Match require(MatchRepository matches) {
        return matches.load().orElseThrow(NoActiveMatchException::new);
    }
}
