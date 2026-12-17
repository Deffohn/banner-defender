package fr.deffohn.bannerdefender.paper.commands;

import fr.deffohn.bannerdefender.domain.model.LocationPos;
import fr.deffohn.bannerdefender.paper.bridge.BannerBlocks;
import fr.deffohn.bannerdefender.paper.bridge.Locations;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Locale;

public final class SetArenaBdCommand {
    private SetArenaBdCommand() {
    }

    public static void run(BdCommandContext ctx, CommandSender sender, String[] args) {
        BdCommandSupport.requireAdmin(sender);
        Player player = BdCommandSupport.requirePlayer(sender);
        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /bd set <lobby|defenders|attackers|banner>", NamedTextColor.GRAY));
            return;
        }
        LocationPos location = Locations.fromPlayer(player);
        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "lobby" -> {
                ctx.apply(ctx.services().configureArena().setLobbySpawn(location));
                ctx.config().saveLobby(location);
            }
            case "defenders" -> {
                ctx.apply(ctx.services().configureArena().setDefenderSpawn(location));
                ctx.config().saveDefenders(location);
            }
            case "attackers" -> {
                ctx.config().addAttackerListSpawn(location);
                ctx.apply(ctx.services().configureArena().syncAttackerSpawnsFromConfig(
                        ctx.config().arena().attackerSpawns()
                ));
                sender.sendMessage(Component.text("Attacker list spawn added.", NamedTextColor.GREEN));
            }
            case "banner" -> {
                Block target = player.getTargetBlockExact(6);
                if (target == null || !BannerBlocks.isBannerMaterial(target.getType())) {
                    sender.sendMessage(Component.text("Look at a banner block.", NamedTextColor.RED));
                    return;
                }
                BannerBlocks.BannerPlacement placement = BannerBlocks.placementFromBannerBlock(target);
                ctx.apply(ctx.services().configureArena().setBanner(placement.banner(), placement.support()));
                ctx.config().saveBanner(placement.banner(), placement.support());
            }
            default -> sender.sendMessage(Component.text("Unknown set target.", NamedTextColor.RED));
        }
    }
}