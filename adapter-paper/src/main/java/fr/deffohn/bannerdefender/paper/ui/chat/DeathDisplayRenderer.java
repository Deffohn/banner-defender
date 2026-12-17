package fr.deffohn.bannerdefender.paper.ui.chat;

import fr.deffohn.bannerdefender.domain.effect.SideEffect;
import fr.deffohn.bannerdefender.domain.match.Match;
import fr.deffohn.bannerdefender.paper.config.PluginConfig;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;

public final class DeathDisplayRenderer {
    private DeathDisplayRenderer() {
    }

    public static void broadcast(PluginConfig config, Match match, SideEffect.DeathAnnouncement announcement) {
        Component line = ChatMessageRenderer.format(
                config,
                match,
                announcement.messageKey(),
                announcement.args()
        );
        Bukkit.getServer().sendMessage(line);
    }
}