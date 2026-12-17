package fr.deffohn.bannerdefender.application.usecase.query;

import fr.deffohn.bannerdefender.application.service.MatchLookup;
import fr.deffohn.bannerdefender.domain.match.state.MatchSnapshot;
import fr.deffohn.bannerdefender.domain.port.MatchRepository;

public final class GetMatchStatus {
    private final MatchRepository matches;

    public GetMatchStatus(MatchRepository matches) {
        this.matches = matches;
    }

    public MatchSnapshot execute() {
        return MatchLookup.require(matches).snapshot();
    }
}
