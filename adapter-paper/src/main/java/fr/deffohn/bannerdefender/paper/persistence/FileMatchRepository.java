package fr.deffohn.bannerdefender.paper.persistence;

import fr.deffohn.bannerdefender.domain.match.arena.ArenaConfig;
import fr.deffohn.bannerdefender.domain.match.state.InGamePersistedState;
import fr.deffohn.bannerdefender.domain.match.Match;
import fr.deffohn.bannerdefender.domain.model.MainPhase;
import fr.deffohn.bannerdefender.domain.port.MatchRepository;
import fr.deffohn.bannerdefender.domain.port.TimeProvider;

import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;

public final class FileMatchRepository implements MatchRepository {
    private final Path stateFile;
    private final TimeProvider time;
    private Match current;

    public FileMatchRepository(Path dataDirectory, TimeProvider time) {
        this.stateFile = dataDirectory.resolve("match-state.yml");
        this.time = Objects.requireNonNull(time, "time");
    }

    @Override
    public synchronized Optional<Match> load() {
        return Optional.ofNullable(current);
    }

  /**
   * Restores an in-progress match from disk when valid; otherwise clears any stale file.
   * Arena layout (including attacker list from config) is applied from {@code arenaLayout}.
   */
    @Override
    public synchronized Optional<Match> loadPersistedInGame(ArenaConfig arenaLayout) {
        if (current != null) {
            if (current.mainPhase() == MainPhase.INGAME && current.gamePhase() != null) {
                current.applyArenaLayoutFromConfig(arenaLayout);
                return Optional.of(current);
            }
            current = null;
            MatchStateYamlMapper.delete(stateFile);
            return Optional.empty();
        }
        Optional<InGamePersistedState> persisted = MatchStateYamlMapper.tryRead(stateFile);
        if (persisted.isEmpty()) {
            MatchStateYamlMapper.delete(stateFile);
            return Optional.empty();
        }
        current = Match.restoreInGame(persisted.get(), arenaLayout, time);
        return Optional.of(current);
    }

    @Override
    public synchronized void save(Match match) {
        this.current = Objects.requireNonNull(match, "match");
        Optional<InGamePersistedState> state = match.capturePersistedState();
        if (state.isPresent()) {
            MatchStateYamlMapper.write(state.get(), stateFile);
        } else {
            MatchStateYamlMapper.delete(stateFile);
        }
    }
}