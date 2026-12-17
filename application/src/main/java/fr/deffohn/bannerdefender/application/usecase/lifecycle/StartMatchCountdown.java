package fr.deffohn.bannerdefender.application.usecase.lifecycle;

import fr.deffohn.bannerdefender.application.service.MatchLookup;
import fr.deffohn.bannerdefender.domain.MatchResult;
import fr.deffohn.bannerdefender.domain.match.Match;
import fr.deffohn.bannerdefender.domain.match.MatchRules;
import fr.deffohn.bannerdefender.domain.port.AttackerSpawnSanitizer;
import fr.deffohn.bannerdefender.domain.port.MatchRepository;

public final class StartMatchCountdown {
    private final MatchRepository matches;

    public StartMatchCountdown(MatchRepository matches) {
        this.matches = matches;
    }

    public MatchResult execute(MatchRules launchRules, AttackerSpawnSanitizer sanitizer) {
        return execute(launchRules, sanitizer, true);
    }

    public MatchResult execute(MatchRules launchRules, AttackerSpawnSanitizer sanitizer, boolean objectivePresent) {
        Match match = MatchLookup.require(matches);
        match.applyLaunchRules(launchRules);
        MatchResult result = match.startCountdown(sanitizer, objectivePresent);
        matches.save(match);
        return result;
    }
}
