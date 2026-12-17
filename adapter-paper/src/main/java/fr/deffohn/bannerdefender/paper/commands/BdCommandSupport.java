package fr.deffohn.bannerdefender.paper.commands;

import fr.deffohn.bannerdefender.domain.exception.DomainException;
import fr.deffohn.bannerdefender.domain.match.outcome.Winner;
import fr.deffohn.bannerdefender.domain.match.team.TeamId;
import fr.deffohn.bannerdefender.domain.model.PlayerId;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Locale;

public final class BdCommandSupport {
    enum CombatSide {
        DEFENDERS,
        ATTACKERS
    }

    private BdCommandSupport() {
    }

    static void requireAdmin(CommandSender sender) {
        if (!sender.hasPermission("bannerdefender.admin")) {
            throw new DomainException("You cannot configure this match");
        }
    }

    static void requireOp(CommandSender sender) {
        if (!sender.isOp()) {
            throw new DomainException("Only operators can assign teams");
        }
    }

    static Player requirePlayer(CommandSender sender) {
        if (sender instanceof Player player) {
            return player;
        }
        throw new DomainException("This command must be run by a player");
    }

    static PlayerId playerId(Player player) {
        return PlayerId.of(player.getUniqueId());
    }

    static CombatSide parseCombatSide(String raw) {
        return switch (raw.toLowerCase(Locale.ROOT)) {
            case "defenders", "defender", "defense" -> CombatSide.DEFENDERS;
            case "attackers", "attacker", "attack" -> CombatSide.ATTACKERS;
            default -> throw new DomainException("Unknown side. Use defenders or attackers");
        };
    }

    static TeamId parseTeam(String raw) {
        return switch (parseCombatSide(raw)) {
            case DEFENDERS -> TeamId.DEFENDERS;
            case ATTACKERS -> TeamId.ATTACKERS;
        };
    }

    static Winner parseWinner(String raw) {
        return switch (parseCombatSide(raw)) {
            case DEFENDERS -> Winner.DEFENDERS;
            case ATTACKERS -> Winner.ATTACKERS;
        };
    }
}