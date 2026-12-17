package fr.deffohn.bannerdefender.domain.playeraction;

import fr.deffohn.bannerdefender.domain.effect.SideEffect;
import fr.deffohn.bannerdefender.domain.model.LocationPos;

import java.util.List;

/**
 * Per-player effect that must survive disconnect or restart.
 * Registered when the match decides it is needed; applied when the player is online
 * (immediately or on next {@code connect}).
 */
public sealed interface PlayerGameAction
        permits PlayerGameAction.Teleport,
        PlayerGameAction.SetGameMode,
        PlayerGameAction.ClearInventory,
        PlayerGameAction.ReplenishVitals,
        PlayerGameAction.ShowMessage {

    record Teleport(LocationPos location) implements PlayerGameAction {
    }

    record SetGameMode(SideEffect.GameMode mode) implements PlayerGameAction {
    }

    record ClearInventory() implements PlayerGameAction {
    }

    record ReplenishVitals() implements PlayerGameAction {
    }

    record ShowMessage(String messageKey, List<Object> args) implements PlayerGameAction {
        public ShowMessage {
            args = List.copyOf(args);
        }

        public static ShowMessage of(String messageKey, Object... args) {
            return new ShowMessage(messageKey, List.of(args));
        }
    }
}