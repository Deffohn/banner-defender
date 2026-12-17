package fr.deffohn.bannerdefender.domain.playeraction;

import fr.deffohn.bannerdefender.domain.effect.SideEffect;
import fr.deffohn.bannerdefender.domain.model.PlayerId;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Translates durable {@link PlayerGameAction} records into ephemeral {@link SideEffect}s.
 * The Paper adapter already applies {@link SideEffect}; no second executor is required.
 */
public final class PlayerGameActions {
    private PlayerGameActions() {
    }

    public static List<SideEffect> toSideEffects(PlayerId playerId, PlayerGameAction action) {
        List<SideEffect> effects = new ArrayList<>(2);
        emit(playerId, action, effects::add);
        return List.copyOf(effects);
    }

    public static void emit(PlayerId playerId, PlayerGameAction action, Consumer<SideEffect> sink) {
        switch (action) {
            case PlayerGameAction.Teleport teleport ->
                    sink.accept(new SideEffect.Teleport(playerId, teleport.location()));
            case PlayerGameAction.SetGameMode setGameMode ->
                    sink.accept(new SideEffect.SetGameMode(playerId, setGameMode.mode()));
            case PlayerGameAction.ClearInventory ignored ->
                    sink.accept(new SideEffect.ClearInventory(playerId));
            case PlayerGameAction.ReplenishVitals ignored ->
                    sink.accept(new SideEffect.ReplenishVitals(playerId));
            case PlayerGameAction.ShowMessage message ->
                    sink.accept(SideEffect.MessagePlayer.of(playerId, message.messageKey(), message.args()));
        }
    }
}