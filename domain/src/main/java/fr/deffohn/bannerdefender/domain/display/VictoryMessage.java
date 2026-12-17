package fr.deffohn.bannerdefender.domain.display;

import java.util.List;

public record VictoryMessage(String titleKey, String chatKey, List<Object> args) {
    public VictoryMessage {
        args = List.copyOf(args);
    }

    public static VictoryMessage of(String titleKey, String chatKey, Object... args) {
        return new VictoryMessage(titleKey, chatKey, List.of(args));
    }
}