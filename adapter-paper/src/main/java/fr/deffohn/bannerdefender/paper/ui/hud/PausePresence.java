package fr.deffohn.bannerdefender.paper.ui.hud;

import fr.deffohn.bannerdefender.domain.model.MainPhase;
import fr.deffohn.bannerdefender.domain.model.PlayerId;
import fr.deffohn.bannerdefender.domain.match.Match;
import fr.deffohn.bannerdefender.domain.match.team.Participant;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public final class PausePresence {
    private PausePresence() {
    }

    static boolean active(Match match) {
        if (match == null) {
            return false;
        }
        if (!match.matchPaused()) {
            return false;
        }
        MainPhase phase = match.mainPhase();
        return phase == MainPhase.STARTING || phase == MainPhase.INGAME;
    }

    public static void apply(Match match) {
        boolean hide = active(match);
        for (Player player : Bukkit.getOnlinePlayers()) {
            Participant participant = match == null
                    ? null
                    : match.participant(PlayerId.of(player.getUniqueId()));
            if (participant == null) {
                continue;
            }
            player.setInvulnerable(hide);
        }
    }
}