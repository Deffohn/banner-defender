package fr.deffohn.bannerdefender.paper.ui.chat;

import fr.deffohn.bannerdefender.domain.match.team.TeamId;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;

public final class QuitMessageRenderer {
    private QuitMessageRenderer() {
    }

    public static Component leftGame(Player player, TeamId teamAtQuit) {
        Component name = Component.text(player.getName(), teamColor(teamAtQuit));
        Component line = Component.text(" left the game", NamedTextColor.YELLOW);
        if (teamAtQuit == null || !teamAtQuit.isCombat()) {
            return Component.text(player.getName(), NamedTextColor.GRAY).append(line);
        }
        return name.append(line).append(Component.text(" (left from ", NamedTextColor.GRAY))
                .append(Component.text(teamLabel(teamAtQuit), teamColor(teamAtQuit)))
                .append(Component.text(")", NamedTextColor.GRAY));
    }

    private static String teamLabel(TeamId team) {
        return switch (team) {
            case DEFENDERS -> "defenders";
            case ATTACKERS -> "attackers";
            case SPECTATOR -> "spectators";
        };
    }

    private static NamedTextColor teamColor(TeamId team) {
        return switch (team) {
            case DEFENDERS -> NamedTextColor.AQUA;
            case ATTACKERS -> NamedTextColor.RED;
            case SPECTATOR -> NamedTextColor.GRAY;
        };
    }
}