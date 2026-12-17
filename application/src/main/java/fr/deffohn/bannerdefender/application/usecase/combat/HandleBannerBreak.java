package fr.deffohn.bannerdefender.application.usecase.combat;

import fr.deffohn.bannerdefender.application.service.MatchLookup;
import fr.deffohn.bannerdefender.domain.BannerBreakResult;
import fr.deffohn.bannerdefender.domain.model.BlockPos;
import fr.deffohn.bannerdefender.domain.match.Match;
import fr.deffohn.bannerdefender.domain.model.PlayerId;
import fr.deffohn.bannerdefender.domain.port.MatchRepository;

public final class HandleBannerBreak {
    private final MatchRepository matches;

    public HandleBannerBreak(MatchRepository matches) {
        this.matches = matches;
    }

    public BannerBreakResult execute(PlayerId playerId, BlockPos broken) {
        Match match = MatchLookup.require(matches);
        BannerBreakResult result = match.handleBannerBreak(playerId, broken);
        matches.save(match);
        return result;
    }
}
