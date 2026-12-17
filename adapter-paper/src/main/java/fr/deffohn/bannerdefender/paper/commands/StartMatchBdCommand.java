package fr.deffohn.bannerdefender.paper.commands;

import fr.deffohn.bannerdefender.domain.exception.DomainException;
import fr.deffohn.bannerdefender.domain.match.Match;
import fr.deffohn.bannerdefender.paper.bridge.BannerBlocks;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;

public final class StartMatchBdCommand {
    private StartMatchBdCommand() {
    }

    public static void run(BdCommandContext ctx, CommandSender sender) {
        BdCommandSupport.requireAdmin(sender);
        Match match = ctx.matches().load().orElseThrow(() -> new DomainException("No match is open"));
        boolean objectivePresent = BannerBlocks.objectivePlacedInWorld(match);
        ctx.apply(ctx.services().startMatchCountdown().execute(
                ctx.config().rules(),
                ctx.attackerSpawnSanitizer(),
                objectivePresent
        ));
        sender.sendMessage(Component.text("Countdown started.", NamedTextColor.GREEN));
    }
}