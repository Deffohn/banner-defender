package fr.deffohn.bannerdefender.paper;

import fr.deffohn.bannerdefender.application.service.ApplicationServices;
import fr.deffohn.bannerdefender.domain.port.MatchRepository;
import fr.deffohn.bannerdefender.domain.repository.SystemTimeProvider;
import fr.deffohn.bannerdefender.paper.bridge.PaperAttackerSpawnSanitizer;
import fr.deffohn.bannerdefender.paper.commands.BdCommandContext;
import fr.deffohn.bannerdefender.paper.config.PluginConfig;
import fr.deffohn.bannerdefender.paper.listener.ArenaProtectionListener;
import fr.deffohn.bannerdefender.paper.listener.DefenderNoGhostListener;
import fr.deffohn.bannerdefender.paper.listener.MatchGameplayListener;
import fr.deffohn.bannerdefender.paper.listener.MatchListener;
import fr.deffohn.bannerdefender.paper.persistence.FileMatchRepository;
import fr.deffohn.bannerdefender.paper.scheduler.MatchTickScheduler;
import fr.deffohn.bannerdefender.paper.sideeffect.PaperEffectExecutor;
import fr.deffohn.bannerdefender.paper.ui.hud.ScoreboardRenderer;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class BannerDefenderPlugin extends JavaPlugin {
    private MatchRepository matches;
    private ApplicationServices services;
    private PaperEffectExecutor effects;

    @Override
    public void onEnable() {
        PluginConfig config = new PluginConfig(this);
        config.ensureDefaults();

        matches = new FileMatchRepository(getDataFolder().toPath(), new SystemTimeProvider());
        services = new ApplicationServices(matches, new SystemTimeProvider());
        ScoreboardRenderer scoreboard = new ScoreboardRenderer(config);
        effects = new PaperEffectExecutor(config, scoreboard, matches);

        effects.apply(services.bootstrapMatch().execute(
                config.rules(),
                config.arena(),
                matches.persistedInGameLoader()
        ).effects());
        effects.apply(services.synchronizeDayTime().execute().effects());

        PluginCommand command = getCommand("bd");
        if (command == null) {
            throw new IllegalStateException("Command bd is missing from plugin.yml");
        }
        BdCommandContext ctx = new BdCommandContext(services, config, effects, new PaperAttackerSpawnSanitizer(), matches);
        BannerDefenderCommand executor = new BannerDefenderCommand(ctx);
        command.setExecutor(executor);
        command.setTabCompleter(executor);

        getServer().getPluginManager().registerEvents(new MatchListener(this, matches, services, effects), this);
        getServer().getPluginManager().registerEvents(new MatchGameplayListener(matches), this);
        getServer().getPluginManager().registerEvents(
                new DefenderNoGhostListener(matches, services, effects),
                this
        );
        getServer().getPluginManager().registerEvents(
                new ArenaProtectionListener(matches),
                this
        );
        new MatchTickScheduler(this, matches, services.tickMatch(), services, effects).start();
        getLogger().info("Banner Defender enabled");
    }

    @Override
    public void onDisable() {
        if (services != null) {
            services.finalizeMatchPersistence().execute();
        }
    }
}