package fr.deffohn.bannerdefender.domain;

import fr.deffohn.bannerdefender.domain.effect.SideEffect;
import fr.deffohn.bannerdefender.domain.event.DomainEvent;

import java.util.List;

public record MatchResult(List<SideEffect> effects, List<DomainEvent> events) {
    public MatchResult {
        effects = List.copyOf(effects);
        events = List.copyOf(events);
    }

    public static MatchResult empty() {
        return new MatchResult(List.of(), List.of());
    }
}
