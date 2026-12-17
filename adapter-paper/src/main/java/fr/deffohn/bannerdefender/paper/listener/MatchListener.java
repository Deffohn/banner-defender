package fr.deffohn.bannerdefender.paper.listener;

import fr.deffohn.bannerdefender.application.service.ApplicationServices;
import fr.deffohn.bannerdefender.domain.BannerBreakResult;
import fr.deffohn.bannerdefender.domain.exception.DomainException;
import fr.deffohn.bannerdefender.domain.match.Match;
import fr.deffohn.bannerdefender.domain.match.team.Participant;
import fr.deffohn.bannerdefender.domain.match.team.TeamId;
import fr.deffohn.bannerdefender.domain.model.PlayerId;
import fr.deffohn.bannerdefender.domain.port.MatchRepository;
import fr.deffohn.bannerdefender.paper.bridge.BannerBlocks;
import fr.deffohn.bannerdefender.paper.bridge.Locations;
import fr.deffohn.bannerdefender.paper.sideeffect.PaperEffectExecutor;
import fr.deffohn.bannerdefender.paper.ui.chat.QuitMessageRenderer;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Optional;
import java.util.logging.Level;

public final class MatchListener implements Listener {
    private final JavaPlugin plugin;
    private final MatchRepository matches;
    private final ApplicationServices services;
    private final PaperEffectExecutor effects;

    public MatchListener(
            JavaPlugin plugin,
            MatchRepository matches,
            ApplicationServices services,
            PaperEffectExecutor effects
    ) {
        this.plugin = plugin;
        this.matches = matches;
        this.services = services;
        this.effects = effects;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        run(() -> effects.apply(services.handlePlayerConnect().execute(id(event.getPlayer())).effects()));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        run(() -> {
            Player player = event.getPlayer();
            PlayerId playerId = id(player);
            TeamId[] teamAtQuit = {TeamId.SPECTATOR};
            matches.load().ifPresent(match -> {
                Participant participant = match.participant(playerId);
                if (participant != null) {
                    teamAtQuit[0] = participant.team();
                }
            });
            effects.apply(services.handlePlayerDisconnect().execute(playerId).effects());
            event.quitMessage(QuitMessageRenderer.leftGame(player, teamAtQuit[0]));
        });
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        run(() -> {
            Match match = matches.load().orElse(null);
            PlayerId playerId = id(event.getEntity());
            if (match != null && match.shouldInterceptDefenderDeath(playerId)) {
                return;
            }
            Player killer = event.getEntity().getKiller();
            Optional<PlayerId> killerId = killer == null || killer.equals(event.getEntity())
                    ? Optional.empty()
                    : Optional.of(id(killer));
            var result = services.handlePlayerDeath().execute(playerId, killerId);
            if (!result.effects().isEmpty()) {
                event.deathMessage(null);
                event.deathScreenMessageOverride(null);
            }
            effects.apply(result.effects());
        });
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        matches.load().ifPresent(match -> {
            Participant participant = match.participant(id(event.getPlayer()));
            if (participant == null) {
                return;
            }
            if (!participant.alive()) {
                match.arena().lobbySpawn()
                        .map(Locations::toBukkit)
                        .ifPresent(event::setRespawnLocation);
                return;
            }
            if (participant.team() == fr.deffohn.bannerdefender.domain.match.team.TeamId.DEFENDERS) {
                match.arena().defenderSpawn()
                        .map(Locations::toBukkit)
                        .ifPresent(event::setRespawnLocation);
            } else if (participant.team() == fr.deffohn.bannerdefender.domain.match.team.TeamId.ATTACKERS) {
                java.util.Optional.ofNullable(match.attackerSpawnFor(participant.id()))
                        .map(Locations::toBukkit)
                        .ifPresent(event::setRespawnLocation);
            }
        });
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onAnyDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        Match match = matches.load().orElse(null);
        if (match == null) {
            return;
        }
        if (match.startingDamageImmunity()) {
            event.setCancelled(true);
            return;
        }
        if (match.isChatMuted(PlayerId.of(player.getUniqueId()))) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) {
            return;
        }
        Player attacker = attacker(event);
        if (attacker == null || attacker.equals(victim)) {
            return;
        }
        Match match = matches.load().orElse(null);
        if (match == null) {
            return;
        }
        if (!match.combatPvpAllowed()) {
            event.setCancelled(true);
            return;
        }
        if (!bothCombatParticipants(match, attacker, victim)) {
            event.setCancelled(true);
        }
    }

    private static boolean bothCombatParticipants(Match match, Player attacker, Player victim) {
        Participant attackerSeat = match.participant(id(attacker));
        Participant victimSeat = match.participant(id(victim));
        if (attackerSeat == null || victimSeat == null) {
            return false;
        }
        return attackerSeat.alive()
                && victimSeat.alive()
                && attackerSeat.online()
                && victimSeat.online()
                && attackerSeat.team().isCombat()
                && victimSeat.team().isCombat();
    }

    @EventHandler
    public void onBreak(BlockBreakEvent event) {
        run(() -> {
            BannerBreakResult result = services.handleBannerBreak().execute(
                    id(event.getPlayer()),
                    Locations.fromBlock(event.getBlock())
            );
            if (result.decision() == BannerBreakResult.Decision.REJECTED) {
                event.setCancelled(true);
            }
            if (result.decision() != BannerBreakResult.Decision.NOT_THE_BANNER) {
                effects.apply(result.result().effects());
            }
        });
    }

    private void run(Runnable action) {
        try {
            action.run();
        } catch (DomainException exception) {
            plugin.getLogger().log(Level.FINE, exception.getMessage(), exception);
        } catch (RuntimeException exception) {
            plugin.getLogger().log(Level.SEVERE, "Banner Defender listener failed", exception);
        }
    }

    private static PlayerId id(Player player) {
        return PlayerId.of(player.getUniqueId());
    }

    private static Player attacker(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player player) {
            return player;
        }
        if (event.getDamager() instanceof Projectile projectile && projectile.getShooter() instanceof Player player) {
            return player;
        }
        return null;
    }
}
