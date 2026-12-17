package fr.deffohn.bannerdefender.application.usecase.lifecycle;

import fr.deffohn.bannerdefender.application.usecase.lobby.CreateOrResetMatch;
import fr.deffohn.bannerdefender.application.usecase.persistence.RecoverPersistedMatch;
import fr.deffohn.bannerdefender.domain.MatchResult;
import fr.deffohn.bannerdefender.domain.match.arena.ArenaConfig;
import fr.deffohn.bannerdefender.domain.match.MatchRules;
import fr.deffohn.bannerdefender.domain.port.MatchRepository;

public final class BootstrapMatch {
    private final CreateOrResetMatch createOrReset;
    private final RecoverPersistedMatch recover;
    private final MatchRepository matches;

    public BootstrapMatch(
            CreateOrResetMatch createOrReset,
            RecoverPersistedMatch recover,
            MatchRepository matches
    ) {
        this.createOrReset = createOrReset;
        this.recover = recover;
        this.matches = matches;
    }

    /**
     * @param loadPersisted callback that returns a match restored from disk, or empty if none / invalid
     */
    public MatchResult execute(
            MatchRules rules,
            ArenaConfig arena,
            java.util.function.Function<ArenaConfig, java.util.Optional<fr.deffohn.bannerdefender.domain.match.Match>> loadPersisted
    ) {
        return loadPersisted.apply(arena)
                .map(match -> {
                    matches.save(match);
                    return recover.execute();
                })
                .orElseGet(() -> createOrReset.execute(rules, arena));
    }
}