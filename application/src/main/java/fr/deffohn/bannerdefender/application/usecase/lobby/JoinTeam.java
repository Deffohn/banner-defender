package fr.deffohn.bannerdefender.application.usecase.lobby;

import fr.deffohn.bannerdefender.application.service.MatchLookup;
import fr.deffohn.bannerdefender.domain.MatchResult;
import fr.deffohn.bannerdefender.domain.match.Match;
import fr.deffohn.bannerdefender.domain.model.PlayerId;
import fr.deffohn.bannerdefender.domain.match.team.TeamId;
import fr.deffohn.bannerdefender.domain.port.MatchRepository;

public final class JoinTeam {
    private final MatchRepository matches;

    public JoinTeam(MatchRepository matches) {
        this.matches = matches;
    }

    public MatchResult execute(PlayerId playerId, TeamId team) {
        Match match = MatchLookup.require(matches);
        MatchResult result = match.joinTeam(playerId, team);
        matches.save(match);
        return result;
    }
}
