package fr.deffohn.bannerdefender.domain.effect;

import fr.deffohn.bannerdefender.domain.daytime.DayTimeDirective;
import fr.deffohn.bannerdefender.domain.model.LocationPos;
import fr.deffohn.bannerdefender.domain.model.PlayerId;
import fr.deffohn.bannerdefender.domain.match.state.MatchSnapshot;
import fr.deffohn.bannerdefender.domain.display.VictoryMessage;

import java.util.List;

public sealed interface SideEffect
        permits SideEffect.Teleport,
        SideEffect.SetGameMode,
        SideEffect.Broadcast,
        SideEffect.MessagePlayer,
        SideEffect.UpdateScoreboard,
        SideEffect.SetPvpEnabled,
        SideEffect.AnnounceVictory,
        SideEffect.ClearInventory,
        SideEffect.ReplenishVitals,
        SideEffect.StartingCountdownTitle,
        SideEffect.DayTime,
        SideEffect.RequestInstantRespawn,
        SideEffect.DefenderRespawnCountdown,
        SideEffect.RefreshPlayerList,
        SideEffect.MatchPauseVisuals,
        SideEffect.DeathAnnouncement {
    enum GameMode {
        SURVIVAL,
        ADVENTURE,
        SPECTATOR,
        CREATIVE
    }

    record Teleport(PlayerId playerId, LocationPos location) implements SideEffect {
    }

    record SetGameMode(PlayerId playerId, GameMode gameMode) implements SideEffect {
    }

    record Broadcast(String messageKey, List<Object> args) implements SideEffect {
        public Broadcast {
            args = List.copyOf(args);
        }

        public static Broadcast of(String messageKey, Object... args) {
            return new Broadcast(messageKey, List.of(args));
        }
    }

    record MessagePlayer(PlayerId playerId, String messageKey, List<Object> args) implements SideEffect {
        public MessagePlayer {
            args = List.copyOf(args);
        }

        public static MessagePlayer of(PlayerId playerId, String messageKey, Object... args) {
            return new MessagePlayer(playerId, messageKey, List.of(args));
        }
    }

    record UpdateScoreboard(MatchSnapshot snapshot) implements SideEffect {
    }

    record SetPvpEnabled(boolean enabled) implements SideEffect {
    }

    record AnnounceVictory(VictoryMessage message) implements SideEffect {
    }

    record ClearInventory(PlayerId playerId) implements SideEffect {
    }

    record ReplenishVitals(PlayerId playerId) implements SideEffect {
    }

    record StartingCountdownTitle(int secondsRemaining) implements SideEffect {
    }

    record DayTime(String world, DayTimeDirective directive) implements SideEffect {
    }

    record DeathAnnouncement(PlayerId victim, String messageKey, List<Object> args) implements SideEffect {
        public DeathAnnouncement {
            args = List.copyOf(args);
        }

        public static DeathAnnouncement of(PlayerId victim, String messageKey, Object... args) {
            return new DeathAnnouncement(victim, messageKey, List.of(args));
        }
    }

    record RequestInstantRespawn(PlayerId playerId) implements SideEffect {
    }

    record DefenderRespawnCountdown(PlayerId playerId, int secondsRemaining) implements SideEffect {
    }

    record RefreshPlayerList() implements SideEffect {
    }

    record MatchPauseVisuals() implements SideEffect {
    }
}