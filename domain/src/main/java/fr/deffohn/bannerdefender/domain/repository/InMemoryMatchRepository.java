package fr.deffohn.bannerdefender.domain.repository;

import fr.deffohn.bannerdefender.domain.match.Match;
import fr.deffohn.bannerdefender.domain.port.MatchRepository;

import java.util.Objects;
import java.util.Optional;

public final class InMemoryMatchRepository implements MatchRepository {
    private Match current;

    @Override
    public synchronized Optional<Match> load() {
        return Optional.ofNullable(current);
    }

    @Override
    public synchronized void save(Match match) {
        this.current = Objects.requireNonNull(match, "match");
    }
}
