package fr.deffohn.bannerdefender.paper.scheduler;

import fr.deffohn.bannerdefender.application.service.ApplicationServices;
import fr.deffohn.bannerdefender.application.usecase.lifecycle.TickMatch;
import fr.deffohn.bannerdefender.domain.port.MatchRepository;
import fr.deffohn.bannerdefender.paper.sideeffect.PaperEffectExecutor;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.logging.Level;

public final class MatchTickScheduler {
    private final JavaPlugin plugin;
    private final MatchRepository matches;
    private final TickMatch tickMatch;
    private final ApplicationServices services;
    private final PaperEffectExecutor effects;

    public MatchTickScheduler(
            JavaPlugin plugin,
            MatchRepository matches,
            TickMatch tickMatch,
            ApplicationServices services,
            PaperEffectExecutor effects
    ) {
        this.plugin = plugin;
        this.matches = matches;
        this.tickMatch = tickMatch;
        this.services = services;
        this.effects = effects;
    }

    public void start() {
        Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, task -> {
            try {
                effects.apply(services.synchronizeDayTime().execute().effects());
                effects.apply(tickMatch.execute().effects());
            } catch (RuntimeException exception) {
                plugin.getLogger().log(Level.SEVERE, "Banner Defender tick failed", exception);
            }
        }, 20L, 20L);
    }
}
