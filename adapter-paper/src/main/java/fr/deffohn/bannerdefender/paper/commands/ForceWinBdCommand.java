package fr.deffohn.bannerdefender.paper.commands;

import fr.deffohn.bannerdefender.domain.exception.DomainException;
import fr.deffohn.bannerdefender.domain.match.outcome.Winner;
import fr.deffohn.bannerdefender.domain.model.PlayerId;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Optional;

public final class ForceWinBdCommand {
    private ForceWinBdCommand() {
    }

    public static void run(BdCommandContext ctx, CommandSender sender, String[] args) {
        BdCommandSupport.requireAdmin(sender);
        if (args.length < 2) {
            sender.sendMessage(Component.text(
                    "Usage: /bd forcewin defenders|attackers [player]",
                    NamedTextColor.GRAY
            ));
            return;
        }
        Winner forcedWinner = BdCommandSupport.parseWinner(args[1]);
        Optional<PlayerId> forcedPlayer = Optional.empty();
        if (forcedWinner == Winner.ATTACKERS) {
            if (args.length < 3) {
                throw new DomainException("Attacker forced victory requires a player name");
            }
            Player forced = Bukkit.getPlayerExact(args[2]);
            if (forced == null) {
                throw new DomainException("Player is not online");
            }
            forcedPlayer = Optional.of(BdCommandSupport.playerId(forced));
        }
        ctx.apply(ctx.services().forceMatchVictory().execute(forcedWinner, forcedPlayer));
        sender.sendMessage(Component.text("Match ended with forced victory.", NamedTextColor.GREEN));
    }
}