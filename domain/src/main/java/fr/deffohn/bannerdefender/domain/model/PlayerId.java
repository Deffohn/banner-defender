package fr.deffohn.bannerdefender.domain.model;

import java.util.Objects;
import java.util.UUID;

public final class PlayerId {
    private final UUID value;

    public PlayerId(UUID value) {
        this.value = Objects.requireNonNull(value, "value");
    }

    public static PlayerId of(UUID value) {
        return new PlayerId(value);
    }

    public UUID value() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof PlayerId playerId)) {
            return false;
        }
        return value.equals(playerId.value);
    }

    @Override
    public int hashCode() {
        return value.hashCode();
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
