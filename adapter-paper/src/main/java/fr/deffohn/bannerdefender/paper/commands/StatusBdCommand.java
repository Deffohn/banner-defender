package fr.deffohn.bannerdefender.paper.commands;

import fr.deffohn.bannerdefender.domain.exception.DomainException;
import fr.deffohn.bannerdefender.domain.match.Match;
import fr.deffohn.bannerdefender.paper.ui.command.MapSettingsRenderer;
import fr.deffohn.bannerdefender.paper.ui.command.StatusRenderer;
import org.bukkit.command.CommandSender;

public final class StatusBdCommand {
    private StatusBdCommand() {
    }

    public static void run(BdCommandContext ctx, CommandSender sender, String[] args) {
        if (args.length >= 2 && "mapsettings".equalsIgnoreCase(args[1])) {
            Match match = ctx.matches().load().orElseThrow(() -> new DomainException("No match is open"));
            MapSettingsRenderer.send(sender, match, ctx.config());
            return;
        }
        Match match = ctx.matches().load().orElse(null);
        var arena = match != null ? match.arena() : ctx.config().arena();
        StatusRenderer.send(
                sender,
                ctx.services().getMatchStatus().execute(),
                arena,
                ctx.config().attackerSpawnMode()
        );
    }
}