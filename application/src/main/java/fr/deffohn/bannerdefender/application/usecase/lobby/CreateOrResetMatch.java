package fr.deffohn.bannerdefender.application.usecase.lobby;

import fr.deffohn.bannerdefender.application.service.MatchLookup;
import fr.deffohn.bannerdefender.domain.MatchResult;
import fr.deffohn.bannerdefender.domain.match.arena.ArenaConfig;
import fr.deffohn.bannerdefender.domain.match.Match;
import fr.deffohn.bannerdefender.domain.match.MatchRules;
import fr.deffohn.bannerdefender.domain.port.MatchRepository;
import fr.deffohn.bannerdefender.domain.port.TimeProvider;

public final class CreateOrResetMatch {
    private final MatchRepository matches;
    private final TimeProvider time;

    public CreateOrResetMatch(MatchRepository matches, TimeProvider time) {
        this.matches = matches;
        this.time = time;
    }

    public MatchResult execute(MatchRules rules, ArenaConfig arena) {
        return matches.load()
                .map(existing -> reset(existing, rules, arena))
                .orElseGet(() -> open(rules, arena));
    }

    private MatchResult reset(Match existing, MatchRules rules, ArenaConfig arena) {
        MatchResult result = existing.reset(rules, arena);
        matches.save(existing);
        return result;
    }

    private MatchResult open(MatchRules rules, ArenaConfig arena) {
        Match created = Match.create(rules, arena, time);
        matches.save(created);
        return created.opened();
    }
}
