package fr.deffohn.bannerdefender.paper.ui.chat;

import fr.deffohn.bannerdefender.domain.model.PlayerId;
import fr.deffohn.bannerdefender.paper.config.PluginConfig;
import fr.deffohn.bannerdefender.domain.match.Match;
import fr.deffohn.bannerdefender.domain.match.team.Participant;
import fr.deffohn.bannerdefender.domain.match.team.TeamId;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ChatMessageRenderer {
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{(\\d+)\\}");

    private ChatMessageRenderer() {
    }

    public static Component format(PluginConfig config, Match match, String key, List<Object> args) {
        String template = config.rawMessage(key);
        Component line = Component.empty();
        Matcher matcher = PLACEHOLDER.matcher(template);
        int cursor = 0;
        NamedTextColor templateColor = templateColor(key);
        while (matcher.find()) {
            if (matcher.start() > cursor) {
                line = line.append(Component.text(template.substring(cursor, matcher.start()), templateColor));
            }
            int index = Integer.parseInt(matcher.group(1));
            Object arg = index < args.size() ? args.get(index) : "";
            line = line.append(argComponent(match, key, arg));
            cursor = matcher.end();
        }
        if (cursor < template.length()) {
            line = line.append(Component.text(template.substring(cursor), templateColor));
        }
        return line;
    }

    private static NamedTextColor templateColor(String messageKey) {
        if (messageKey.startsWith("player-death")
                || messageKey.startsWith("victory-chat")
                || messageKey.startsWith("victory-subtitle")) {
            return NamedTextColor.GRAY;
        }
        if (messageKey.startsWith("victory-title")) {
            return NamedTextColor.GOLD;
        }
        return NamedTextColor.YELLOW;
    }

    private static Component argComponent(Match match, String messageKey, Object arg) {
        if (arg instanceof PlayerId playerId) {
            return Component.text(resolveName(playerId), colorForPlayer(match, messageKey, playerId));
        }
        if (arg instanceof TeamId team) {
            return Component.text(teamLabel(team), NamedTextColor.YELLOW);
        }
        return Component.text(String.valueOf(arg), NamedTextColor.YELLOW);
    }

    private static TextColor colorForPlayer(Match match, String messageKey, PlayerId playerId) {
        Participant participant = match.participant(playerId);
        if (participant == null) {
            return NamedTextColor.GRAY;
        }
        return switch (participant.team()) {
            case DEFENDERS -> NamedTextColor.AQUA;
            case ATTACKERS -> NamedTextColor.RED;
            case SPECTATOR -> NamedTextColor.GRAY;
        };
    }

    private static String resolveName(PlayerId playerId) {
        Player online = Bukkit.getPlayer(playerId.value());
        if (online != null) {
            return online.getName();
        }
        String offline = Bukkit.getOfflinePlayer(playerId.value()).getName();
        return offline != null ? offline : playerId.value().toString();
    }

    private static String teamLabel(TeamId team) {
        return switch (team) {
            case DEFENDERS -> "defenders";
            case ATTACKERS -> "attackers";
            case SPECTATOR -> "spectators";
        };
    }
}