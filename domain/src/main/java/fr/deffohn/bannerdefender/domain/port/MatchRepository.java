package fr.deffohn.bannerdefender.domain.port;

import fr.deffohn.bannerdefender.domain.match.arena.ArenaConfig;
import fr.deffohn.bannerdefender.domain.match.Match;

import java.util.Optional;
import java.util.function.Function;

public interface MatchRepository {
    Optional<Match> load();

    void save(Match match);

    /**
     * Restores an in-progress match from external storage when valid; default is in-memory only.
     */
    default Optional<Match> loadPersistedInGame(ArenaConfig arenaLayout) {
        return Optional.empty();
    }

    default Function<ArenaConfig, Optional<Match>> persistedInGameLoader() {
        return this::loadPersistedInGame;
    }
}
