package fr.deffohn.bannerdefender.paper.commands;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;

public final class LifecycleBdCommands {
    private LifecycleBdCommands() {
    }

    public static void stop(BdCommandContext ctx, CommandSender sender) {
        BdCommandSupport.requireAdmin(sender);
        ctx.apply(ctx.services().stopMatch().execute());
        sender.sendMessage(Component.text("Match reset to the lobby.", NamedTextColor.GREEN));
    }

    public static void pause(BdCommandContext ctx, CommandSender sender) {
        BdCommandSupport.requireAdmin(sender);
        ctx.apply(ctx.services().pauseMatch().execute());
        sender.sendMessage(Component.text("Match paused.", NamedTextColor.YELLOW));
    }

    public static void unpause(BdCommandContext ctx, CommandSender sender) {
        BdCommandSupport.requireAdmin(sender);
        ctx.apply(ctx.services().unpauseMatch().execute());
        sender.sendMessage(Component.text("Match resumed.", NamedTextColor.GREEN));
    }
}