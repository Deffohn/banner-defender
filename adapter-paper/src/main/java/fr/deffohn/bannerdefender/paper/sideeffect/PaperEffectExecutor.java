package fr.deffohn.bannerdefender.paper.sideeffect;

import fr.deffohn.bannerdefender.domain.daytime.DayTimeDirective;
import fr.deffohn.bannerdefender.domain.effect.SideEffect;
import fr.deffohn.bannerdefender.domain.model.PlayerId;
import fr.deffohn.bannerdefender.domain.match.Match;
import fr.deffohn.bannerdefender.domain.match.team.TeamId;
import fr.deffohn.bannerdefender.domain.port.MatchRepository;
import fr.deffohn.bannerdefender.paper.bridge.Locations;
import fr.deffohn.bannerdefender.paper.config.PluginConfig;
import fr.deffohn.bannerdefender.paper.ui.chat.ChatMessageRenderer;
import fr.deffohn.bannerdefender.paper.ui.chat.DeathDisplayRenderer;
import fr.deffohn.bannerdefender.paper.ui.hud.NametagTeams;
import fr.deffohn.bannerdefender.paper.ui.hud.PausePresence;
import fr.deffohn.bannerdefender.paper.ui.hud.PlayerListColors;
import fr.deffohn.bannerdefender.paper.ui.hud.ScoreboardRenderer;
import fr.deffohn.bannerdefender.paper.ui.hud.VictoryDisplayRenderer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.List;

public final class PaperEffectExecutor {
    private final PluginConfig config;
    private final ScoreboardRenderer scoreboard;
    private final MatchRepository matches;

    public PaperEffectExecutor(PluginConfig config, ScoreboardRenderer scoreboard, MatchRepository matches) {
        this.config = config;
        this.scoreboard = scoreboard;
        this.matches = matches;
    }

    public void apply(List<SideEffect> effects) {
        Match match = matches.load().orElse(null);
        for (SideEffect effect : effects) {
            switch (effect) {
                case SideEffect.Teleport teleport -> teleport(teleport);
                case SideEffect.SetGameMode setGameMode -> setGameMode(setGameMode);
                case SideEffect.Broadcast broadcast -> broadcast(match, broadcast);
                case SideEffect.MessagePlayer message -> message(match, message);
                case SideEffect.UpdateScoreboard update -> {
                    scoreboard.render(update.snapshot(), match);
                    PlayerListColors.refreshAll(match);
                }
                case SideEffect.SetPvpEnabled ignored -> {
                    // Match.pvpEnabled() is the source of truth for the damage listener.
                }
                case SideEffect.AnnounceVictory victory -> VictoryDisplayRenderer.show(config, match, victory.message());
                case SideEffect.StartingCountdownTitle title -> startingTitle(title);
                case SideEffect.DayTime dayTime -> applyDayTime(dayTime);
                case SideEffect.RequestInstantRespawn respawn -> instantRespawn(respawn);
                case SideEffect.DefenderRespawnCountdown countdown -> defenderCountdown(countdown);
                case SideEffect.RefreshPlayerList ignored -> {
                    PlayerListColors.refreshAll(match);
                    NametagTeams.apply(scoreboard.board(), match);
                    PausePresence.apply(match);
                }
                case SideEffect.MatchPauseVisuals ignored -> {
                    PlayerListColors.refreshAll(match);
                    NametagTeams.apply(scoreboard.board(), match);
                    PausePresence.apply(match);
                }
                case SideEffect.ClearInventory clear -> clearInventory(clear);
                case SideEffect.ReplenishVitals replenish -> replenishVitals(replenish);
                case SideEffect.DeathAnnouncement death -> DeathDisplayRenderer.broadcast(config, match, death);
            }
        }
    }

    private void broadcast(Match match, SideEffect.Broadcast effect) {
        Bukkit.broadcast(formatMessage(match, effect.messageKey(), effect.args()));
    }

    private void message(Match match, SideEffect.MessagePlayer effect) {
        Player player = player(effect.playerId());
        if (player == null) {
            return;
        }
        player.sendMessage(formatMessage(match, effect.messageKey(), effect.args()));
    }

    private Component formatMessage(Match match, String key, List<Object> args) {
        if (match == null) {
            return Component.text(config.format(key, resolveArgs(args)), NamedTextColor.YELLOW);
        }
        return ChatMessageRenderer.format(config, match, key, args);
    }

    private void teleport(SideEffect.Teleport effect) {
        Player player = player(effect.playerId());
        if (player == null) {
            return;
        }
        Location location = Locations.toBukkit(effect.location());
        if (location != null) {
            player.teleport(location);
        }
    }

    private void setGameMode(SideEffect.SetGameMode effect) {
        Player player = player(effect.playerId());
        if (player == null) {
            return;
        }
        player.setGameMode(org.bukkit.GameMode.valueOf(effect.gameMode().name()));
    }

    private static void clearInventory(SideEffect.ClearInventory effect) {
        Player player = player(effect.playerId());
        if (player == null) {
            return;
        }
        player.getInventory().clear();
        player.getInventory().setArmorContents(new org.bukkit.inventory.ItemStack[4]);
    }

    private static void replenishVitals(SideEffect.ReplenishVitals effect) {
        Player player = player(effect.playerId());
        if (player == null) {
            return;
        }
        player.setHealth(player.getMaxHealth());
        player.setFoodLevel(20);
        player.setSaturation(20f);
        player.setExhaustion(0f);
    }

    private static void startingTitle(SideEffect.StartingCountdownTitle effect) {
        Title title = Title.title(
                Component.text("Match starting", NamedTextColor.GOLD),
                Component.text(String.valueOf(effect.secondsRemaining()), NamedTextColor.RED),
                Title.Times.times(Duration.ofMillis(250), Duration.ofMillis(950), Duration.ofMillis(250))
        );
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.showTitle(title);
        }
    }

    private static void applyDayTime(SideEffect.DayTime effect) {
        World world = Bukkit.getWorld(effect.world());
        if (world == null) {
            return;
        }
        DayTimeDirective directive = effect.directive();
        directive.setTimeTicks().ifPresent(world::setTime);
        world.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, directive.daylightCycleEnabled());
    }

    private static void instantRespawn(SideEffect.RequestInstantRespawn effect) {
        Player player = player(effect.playerId());
        if (player == null || !player.isDead()) {
            return;
        }
        player.spigot().respawn();
    }

    private static void defenderCountdown(SideEffect.DefenderRespawnCountdown effect) {
        Player player = player(effect.playerId());
        if (player == null) {
            return;
        }
        player.sendActionBar(
                Component.text(effect.secondsRemaining() + "s", NamedTextColor.AQUA)
        );
    }

    private static List<Object> resolveArgs(List<Object> args) {
        return args.stream().map(PaperEffectExecutor::resolveArg).toList();
    }

    private static Object resolveArg(Object arg) {
        if (arg instanceof PlayerId playerId) {
            Player online = Bukkit.getPlayer(playerId.value());
            if (online != null) {
                return online.getName();
            }
            String offline = Bukkit.getOfflinePlayer(playerId.value()).getName();
            return offline != null ? offline : playerId.value().toString();
        }
        if (arg instanceof TeamId team) {
            return switch (team) {
                case DEFENDERS -> "defenders";
                case ATTACKERS -> "attackers";
                case SPECTATOR -> "spectators";
            };
        }
        return arg;
    }

    private static Player player(PlayerId playerId) {
        return Bukkit.getPlayer(playerId.value());
    }
}