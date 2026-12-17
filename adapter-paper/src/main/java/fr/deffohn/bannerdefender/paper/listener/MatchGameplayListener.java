package fr.deffohn.bannerdefender.paper.listener;

import fr.deffohn.bannerdefender.domain.model.PlayerId;
import fr.deffohn.bannerdefender.domain.match.Match;
import fr.deffohn.bannerdefender.domain.port.MatchRepository;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerMoveEvent;

import java.util.Locale;

public final class MatchGameplayListener implements Listener {
    private final MatchRepository matches;

    public MatchGameplayListener(MatchRepository matches) {
        this.matches = matches;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (event.getTo() == null) {
            return;
        }
        if (event.getFrom().getBlockX() == event.getTo().getBlockX()
                && event.getFrom().getBlockY() == event.getTo().getBlockY()
                && event.getFrom().getBlockZ() == event.getTo().getBlockZ()) {
            return;
        }
        Match match = matches.load().orElse(null);
        if (match == null) {
            return;
        }
        PlayerId playerId = PlayerId.of(event.getPlayer().getUniqueId());
        if (match.isCombatMovementLocked(playerId)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPrivateMessage(PlayerCommandPreprocessEvent event) {
        Match match = matches.load().orElse(null);
        if (match == null) {
            return;
        }
        String message = event.getMessage().toLowerCase(Locale.ROOT);
        if (!message.startsWith("/msg ")
                && !message.startsWith("/tell ")
                && !message.startsWith("/w ")
                && !message.startsWith("/whisper ")
                && !message.startsWith("/r ")
                && !message.startsWith("/reply ")) {
            return;
        }
        PlayerId playerId = PlayerId.of(event.getPlayer().getUniqueId());
        if (match.isChatMuted(playerId)) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(Component.text("You cannot message while respawning.", NamedTextColor.GRAY));
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncChatEvent event) {
        Match match = matches.load().orElse(null);
        if (match == null) {
            return;
        }
        PlayerId playerId = PlayerId.of(event.getPlayer().getUniqueId());
        if (match.isChatMuted(playerId)) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(Component.text("You cannot chat while respawning.", NamedTextColor.GRAY));
        }
    }
}