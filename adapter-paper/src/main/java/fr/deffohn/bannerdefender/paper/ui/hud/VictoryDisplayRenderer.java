package fr.deffohn.bannerdefender.paper.ui.hud;

import fr.deffohn.bannerdefender.domain.display.VictoryMessage;
import fr.deffohn.bannerdefender.paper.config.PluginConfig;
import fr.deffohn.bannerdefender.paper.ui.chat.ChatMessageRenderer;
import fr.deffohn.bannerdefender.domain.match.Match;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.List;

public final class VictoryDisplayRenderer {
    private VictoryDisplayRenderer() {
    }

    public static void show(PluginConfig config, Match match, VictoryMessage message) {
        Component title = ChatMessageRenderer.format(config, match, message.titleKey(), message.args());
        Component chat = ChatMessageRenderer.format(config, match, message.chatKey(), message.args());
        Component subtitle = subtitle(config, match, message);
        Title screen = Title.title(
                title,
                subtitle,
                Title.Times.times(Duration.ofMillis(500), Duration.ofSeconds(4), Duration.ofMillis(750))
        );
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.showTitle(screen);
        }
        Bukkit.getServer().sendMessage(chat);
    }

    private static Component subtitle(PluginConfig config, Match match, VictoryMessage message) {
        return switch (message.chatKey()) {
            case "victory-chat-attacker-banner", "victory-chat-attacker-banner-unknown" ->
                    ChatMessageRenderer.format(config, match, "victory-subtitle-banner-destroyed", List.of());
            case "victory-chat-attacker-forced" ->
                    ChatMessageRenderer.format(config, match, "victory-subtitle-forced", List.of());
            default -> Component.empty();
        };
    }

    static String scoreboardLine(PluginConfig config, Match match, VictoryMessage message) {
        List<Object> resolved = message.args().stream().map(arg -> resolveArg(arg)).toList();
        String chat = config.format(message.chatKey(), resolved);
        if (chat.length() > 36) {
            return chat.substring(0, 36);
        }
        return chat;
    }

    private static Object resolveArg(Object arg) {
        if (arg instanceof fr.deffohn.bannerdefender.domain.model.PlayerId playerId) {
            Player online = Bukkit.getPlayer(playerId.value());
            if (online != null) {
                return online.getName();
            }
            String offline = Bukkit.getOfflinePlayer(playerId.value()).getName();
            return offline != null ? offline : playerId.value().toString();
        }
        return arg;
    }
}