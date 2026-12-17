package fr.deffohn.bannerdefender.paper.ui.hud;

import fr.deffohn.bannerdefender.domain.model.PlayerId;
import fr.deffohn.bannerdefender.domain.match.Match;
import fr.deffohn.bannerdefender.domain.match.team.Participant;
import fr.deffohn.bannerdefender.domain.match.team.TeamId;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public final class PlayerListColors {
    private PlayerListColors() {
    }

    public static void refreshAll(Match match) {
        if (match == null) {
            return;
        }
        for (Player online : Bukkit.getOnlinePlayers()) {
            PlayerId id = PlayerId.of(online.getUniqueId());
            Participant participant = match.participant(id);
            Component name = Component.text(online.getName(), colorFor(participant));
            online.playerListName(name);
        }
    }

    static TextColor colorForTeam(TeamId team) {
        if (team == null) {
            return NamedTextColor.GRAY;
        }
        return switch (team) {
            case DEFENDERS -> NamedTextColor.AQUA;
            case ATTACKERS -> NamedTextColor.RED;
            case SPECTATOR -> NamedTextColor.GRAY;
        };
    }

    static TextColor colorFor(Participant participant) {
        if (participant == null) {
            return NamedTextColor.GRAY;
        }
        if (!participant.alive() && participant.team().isCombat()) {
            return NamedTextColor.BLACK;
        }
        return switch (participant.team()) {
            case DEFENDERS -> NamedTextColor.AQUA;
            case ATTACKERS -> NamedTextColor.RED;
            case SPECTATOR -> NamedTextColor.GRAY;
        };
    }
}