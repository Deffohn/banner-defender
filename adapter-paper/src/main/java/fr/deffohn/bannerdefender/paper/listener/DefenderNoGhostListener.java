package fr.deffohn.bannerdefender.paper.listener;

import fr.deffohn.bannerdefender.application.service.ApplicationServices;
import fr.deffohn.bannerdefender.domain.model.PlayerId;
import fr.deffohn.bannerdefender.domain.match.Match;
import fr.deffohn.bannerdefender.domain.port.MatchRepository;
import fr.deffohn.bannerdefender.paper.sideeffect.PaperEffectExecutor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Optional;

public final class DefenderNoGhostListener implements Listener {
    private final MatchRepository matches;
    private final ApplicationServices services;
    private final PaperEffectExecutor effects;

    public DefenderNoGhostListener(
            MatchRepository matches,
            ApplicationServices services,
            PaperEffectExecutor effects
    ) {
        this.matches = matches;
        this.services = services;
        this.effects = effects;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFatalDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        Match match = matches.load().orElse(null);
        if (match == null) {
            return;
        }
        PlayerId playerId = PlayerId.of(player.getUniqueId());
        if (!match.shouldInterceptDefenderDeath(playerId)) {
            return;
        }
        if (player.getHealth() - event.getFinalDamage() > 0) {
            return;
        }
        event.setCancelled(true);
        dropInventory(player);
        player.setHealth(player.getMaxHealth());
        player.setFoodLevel(20);
        player.setSaturation(20f);
        player.setFireTicks(0);
        effects.apply(services.handlePlayerDeath().execute(playerId, killerFrom(event, player)).effects());
    }

    private static Optional<PlayerId> killerFrom(EntityDamageEvent event, Player victim) {
        if (!(event instanceof EntityDamageByEntityEvent byEntity)) {
            return Optional.empty();
        }
        org.bukkit.entity.Entity damager = byEntity.getDamager();
        Player killer = null;
        if (damager instanceof Player player) {
            killer = player;
        } else if (damager instanceof org.bukkit.entity.Projectile projectile
                && projectile.getShooter() instanceof Player shooter) {
            killer = shooter;
        }
        if (killer == null || killer.equals(victim)) {
            return Optional.empty();
        }
        return Optional.of(PlayerId.of(killer.getUniqueId()));
    }

    private static void dropInventory(Player player) {
        for (ItemStack stack : player.getInventory().getContents()) {
            if (stack == null || stack.getType().isAir()) {
                continue;
            }
            player.getWorld().dropItemNaturally(player.getLocation(), stack.clone());
        }
        for (ItemStack stack : player.getInventory().getArmorContents()) {
            if (stack == null || stack.getType().isAir()) {
                continue;
            }
            player.getWorld().dropItemNaturally(player.getLocation(), stack.clone());
        }
        player.getInventory().clear();
        player.getInventory().setArmorContents(new ItemStack[4]);
    }
}