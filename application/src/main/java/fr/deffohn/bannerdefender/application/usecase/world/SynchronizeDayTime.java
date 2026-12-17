package fr.deffohn.bannerdefender.application.usecase.world;

import fr.deffohn.bannerdefender.application.service.MatchLookup;
import fr.deffohn.bannerdefender.domain.MatchResult;
import fr.deffohn.bannerdefender.domain.match.Match;
import fr.deffohn.bannerdefender.domain.port.MatchRepository;

public final class SynchronizeDayTime {
    private final MatchRepository matches;

    public SynchronizeDayTime(MatchRepository matches) {
        this.matches = matches;
    }

    public MatchResult execute() {
        Match match = MatchLookup.require(matches);
        return match.reconcileDayTime();
    }
}