package fr.deffohn.bannerdefender.paper.ui.command;

import fr.deffohn.bannerdefender.domain.model.MainPhase;
import fr.deffohn.bannerdefender.domain.match.arena.ArenaConfig;
import fr.deffohn.bannerdefender.domain.display.VictoryMessages;
import fr.deffohn.bannerdefender.domain.match.state.MatchSnapshot;
import fr.deffohn.bannerdefender.domain.match.outcome.Winner;

import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.command.CommandSender;

import java.util.ArrayList;
import java.util.List;

public final class StatusRenderer {
    private StatusRenderer() {
    }

    public static void send(CommandSender sender, MatchSnapshot snapshot, ArenaConfig arena, String attackerMode) {
        sender.sendMessage(header(snapshot));
        sender.sendMessage(phaseLine(snapshot));
        sender.sendMessage(teamsLine(snapshot));
        sender.sendMessage(pvpLine(snapshot));
        if (snapshot.matchPaused()) {
            sender.sendMessage(Component.text("Paused: ", NamedTextColor.GRAY)
                    .append(Component.text("YES", NamedTextColor.RED))
                    .append(Component.text(" — use /bd unpause", NamedTextColor.DARK_GRAY)));
        }
        sender.sendMessage(arenaLine(snapshot, arena, attackerMode));
        if (snapshot.winner() != Winner.NONE || snapshot.mainPhase() == MainPhase.ENDINGGAME) {
            sender.sendMessage(outcomeLine(snapshot));
        }
    }

    private static Component header(MatchSnapshot snapshot) {
        return Component.text("Banner Defender", NamedTextColor.GOLD, TextDecoration.BOLD);
    }

    private static Component phaseLine(MatchSnapshot snapshot) {
        String game = snapshot.gamePhase() == null ? "—" : snapshot.gamePhase().name();
        NamedTextColor phaseColor = switch (snapshot.mainPhase()) {
            case LOBBY -> NamedTextColor.GREEN;
            case STARTING -> NamedTextColor.YELLOW;
            case INGAME -> NamedTextColor.AQUA;
            case ENDINGGAME -> NamedTextColor.LIGHT_PURPLE;
        };
        Component line = Component.text("Phase: ", NamedTextColor.GRAY)
                .append(Component.text(snapshot.mainPhase().name(), phaseColor))
                .append(Component.text(" / ", NamedTextColor.DARK_GRAY))
                .append(Component.text(game, NamedTextColor.WHITE));
        String timer = timerHint(snapshot);
        if (!timer.isEmpty()) {
            line = line.append(Component.text(" · ", NamedTextColor.DARK_GRAY))
                    .append(Component.text(timer, NamedTextColor.GOLD));
        }
        return line;
    }

    private static String timerHint(MatchSnapshot snapshot) {
        if (snapshot.mainPhase() == MainPhase.STARTING && snapshot.startingCountdownRemaining() > 0) {
            return snapshot.startingCountdownRemaining() + "s to start";
        }
        if (snapshot.mainPhase() != MainPhase.INGAME || snapshot.gamePhase() == null) {
            return "";
        }
        return switch (snapshot.gamePhase()) {
            case LANDING -> snapshot.landingRemaining() > 0
                    ? "landing " + snapshot.landingRemaining() + "s"
                    : "";
            case PREPARATION -> snapshot.assaultCountdownRemaining() > 0
                    ? "assault in " + snapshot.assaultCountdownRemaining() + "s"
                    : "preparation";
            case ASSAULT -> snapshot.maxDurationSeconds() > 0
                    ? "elapsed " + snapshot.elapsedSeconds() + "s / " + snapshot.maxDurationSeconds() + "s"
                    : "elapsed " + snapshot.elapsedSeconds() + "s";
        };
    }

    private static Component teamsLine(MatchSnapshot snapshot) {
        return Component.text("Teams: ", NamedTextColor.GRAY)
                .append(Component.text("defenders ", NamedTextColor.AQUA))
                .append(Component.text(String.valueOf(snapshot.aliveDefenders()), NamedTextColor.WHITE))
                .append(Component.text(" · ", NamedTextColor.DARK_GRAY))
                .append(Component.text("attackers ", NamedTextColor.RED))
                .append(Component.text(String.valueOf(snapshot.aliveAttackers()), NamedTextColor.WHITE));
    }

    private static Component pvpLine(MatchSnapshot snapshot) {
        NamedTextColor color = snapshot.pvpEnabled() ? NamedTextColor.RED : NamedTextColor.GREEN;
        String label = snapshot.pvpEnabled() ? "ON" : "OFF";
        return Component.text("PvP: ", NamedTextColor.GRAY)
                .append(Component.text(label, color));
    }

    private static Component arenaLine(MatchSnapshot snapshot, ArenaConfig arena, String attackerMode) {
        boolean ready = snapshot.arenaReady();
        Component line = Component.text("Arena: ", NamedTextColor.GRAY)
                .append(Component.text(ready ? "ready" : "incomplete", ready ? NamedTextColor.GREEN : NamedTextColor.RED))
                .append(Component.text(" · attackers ", NamedTextColor.DARK_GRAY))
                .append(Component.text(attackerMode, NamedTextColor.WHITE));
        if (!ready) {
            List<String> missing = missingArenaPieces(arena);
            if (!missing.isEmpty()) {
                line = line.append(Component.newline())
                        .append(Component.text("  missing: ", NamedTextColor.DARK_GRAY))
                        .append(Component.text(String.join(", ", missing), NamedTextColor.RED));
            }
            line = line.append(Component.newline())
                    .append(Component.text("  use /bd status mapsettings for coordinates", NamedTextColor.DARK_GRAY));
        }
        return line;
    }

    private static List<String> missingArenaPieces(ArenaConfig arena) {
        List<String> missing = new ArrayList<>();
        if (arena.lobbySpawn().isEmpty()) {
            missing.add("lobby");
        }
        if (arena.defenderSpawn().isEmpty()) {
            missing.add("defenders");
        }
        if (!arena.attackerSpawns().isConfigured()) {
            missing.add("attacker spawns");
        }
        if (arena.bannerPosition().isEmpty()) {
            missing.add("banner");
        }
        if (arena.bannerSupportPosition().isEmpty()) {
            missing.add("banner support");
        }
        return missing;
    }

    private static Component outcomeLine(MatchSnapshot snapshot) {
        String summary = VictoryMessages.forOutcome(
                snapshot.winner(),
                snapshot.winReason(),
                Optional.ofNullable(snapshot.individualVictor())
        ).chatKey();
        return Component.text("Outcome: ", NamedTextColor.GRAY)
                .append(Component.text(summary, NamedTextColor.GOLD));
    }
}