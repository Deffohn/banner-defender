package fr.deffohn.bannerdefender.paper;

import fr.deffohn.bannerdefender.domain.exception.DomainException;
import fr.deffohn.bannerdefender.paper.commands.BdCommandContext;
import fr.deffohn.bannerdefender.paper.commands.ForceWinBdCommand;
import fr.deffohn.bannerdefender.paper.commands.JoinLeaveBdCommands;
import fr.deffohn.bannerdefender.paper.commands.LifecycleBdCommands;
import fr.deffohn.bannerdefender.paper.commands.SetArenaBdCommand;
import fr.deffohn.bannerdefender.paper.commands.StartMatchBdCommand;
import fr.deffohn.bannerdefender.paper.commands.StatusBdCommand;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

public final class BannerDefenderCommand implements CommandExecutor, TabCompleter {
    private final BdCommandContext ctx;

    public BannerDefenderCommand(BdCommandContext ctx) {
        this.ctx = ctx;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(Component.text(
                    "Usage: /bd <start|stop|pause|unpause|join|leave|set|status|forcewin>",
                    NamedTextColor.GRAY
            ));
            return true;
        }
        try {
            switch (args[0].toLowerCase(Locale.ROOT)) {
                case "start" -> StartMatchBdCommand.run(ctx, sender);
                case "forcewin" -> ForceWinBdCommand.run(ctx, sender, args);
                case "stop" -> LifecycleBdCommands.stop(ctx, sender);
                case "pause" -> LifecycleBdCommands.pause(ctx, sender);
                case "unpause" -> LifecycleBdCommands.unpause(ctx, sender);
                case "join" -> JoinLeaveBdCommands.join(ctx, sender, args);
                case "leave" -> JoinLeaveBdCommands.leave(ctx, sender);
                case "set" -> SetArenaBdCommand.run(ctx, sender, args);
                case "status" -> StatusBdCommand.run(ctx, sender, args);
                default -> sender.sendMessage(Component.text("Unknown subcommand.", NamedTextColor.RED));
            }
        } catch (DomainException exception) {
            sender.sendMessage(Component.text(exception.getMessage(), NamedTextColor.RED));
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return List.of("start", "stop", "pause", "unpause", "join", "leave", "set", "status", "forcewin");
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("forcewin")) {
            return List.of("defenders", "attackers");
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("forcewin")
                && args[1].equalsIgnoreCase("attackers")) {
            return Bukkit.getOnlinePlayers().stream().map(Player::getName).sorted().toList();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("status")) {
            return List.of("mapsettings");
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("join")) {
            return List.of("defenders", "attackers");
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("join")) {
            return Bukkit.getOnlinePlayers().stream().map(Player::getName).sorted().toList();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("set")) {
            return List.of("lobby", "defenders", "attackers", "banner");
        }
        return List.of();
    }
}
