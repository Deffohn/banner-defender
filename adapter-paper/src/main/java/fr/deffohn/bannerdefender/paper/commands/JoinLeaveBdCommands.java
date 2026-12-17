package fr.deffohn.bannerdefender.paper.commands;

import fr.deffohn.bannerdefender.domain.exception.DomainException;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class JoinLeaveBdCommands {
    private JoinLeaveBdCommands() {
    }

    public static void join(BdCommandContext ctx, CommandSender sender, String[] args) {
        BdCommandSupport.requireOp(sender);
        if (args.length < 3) {
            sender.sendMessage(Component.text(
                    "Usage: /bd join <defenders|attackers> <player>",
                    NamedTextColor.GRAY
            ));
            return;
        }
        Player target = Bukkit.getPlayerExact(args[2]);
        if (target == null) {
            throw new DomainException("Player is not online");
        }
        ctx.apply(ctx.services().joinTeam().execute(
                BdCommandSupport.playerId(target),
                BdCommandSupport.parseTeam(args[1])
        ));
    }

    public static void leave(BdCommandContext ctx, CommandSender sender) {
        Player player = BdCommandSupport.requirePlayer(sender);
        ctx.apply(ctx.services().leaveTeam().execute(BdCommandSupport.playerId(player)));
    }
}