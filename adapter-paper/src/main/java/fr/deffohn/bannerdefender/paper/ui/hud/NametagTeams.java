package fr.deffohn.bannerdefender.paper.ui.hud;

import fr.deffohn.bannerdefender.domain.model.PlayerId;
import fr.deffohn.bannerdefender.domain.match.Match;
import fr.deffohn.bannerdefender.domain.match.team.Participant;
import fr.deffohn.bannerdefender.domain.match.team.TeamId;
import org.bukkit.scoreboard.Team.Option;
import org.bukkit.scoreboard.Team.OptionStatus;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

public final class NametagTeams {
    private static final String DEFENDERS = "bd_defenders";
    private static final String ATTACKERS = "bd_attackers";
    private static final String SPECTATORS = "bd_spectators";
    private static final String ELIMINATED = "bd_eliminated";

    private NametagTeams() {
    }

    public static void apply(Scoreboard board, Match match) {
        Team defenders = ensureTeam(board, DEFENDERS, NamedTextColor.AQUA);
        Team attackers = ensureTeam(board, ATTACKERS, NamedTextColor.RED);
        Team spectators = ensureTeam(board, SPECTATORS, NamedTextColor.GRAY);
        Team eliminated = ensureTeam(board, ELIMINATED, NamedTextColor.DARK_GRAY);
        clearEntries(defenders, attackers, spectators, eliminated);
        OptionStatus nameTagVisibility = PausePresence.active(match)
                ? OptionStatus.NEVER
                : OptionStatus.ALWAYS;
        defenders.setOption(Option.NAME_TAG_VISIBILITY, nameTagVisibility);
        attackers.setOption(Option.NAME_TAG_VISIBILITY, nameTagVisibility);
        spectators.setOption(Option.NAME_TAG_VISIBILITY, nameTagVisibility);
        eliminated.setOption(Option.NAME_TAG_VISIBILITY, nameTagVisibility);
        if (match == null) {
            return;
        }
        for (Player online : Bukkit.getOnlinePlayers()) {
            Participant participant = match.participant(PlayerId.of(online.getUniqueId()));
            teamFor(participant, defenders, attackers, spectators, eliminated).addEntry(online.getName());
        }
    }

    private static Team teamFor(
            Participant participant,
            Team defenders,
            Team attackers,
            Team spectators,
            Team eliminated
    ) {
        if (participant == null) {
            return spectators;
        }
        if (!participant.alive() && participant.team().isCombat()) {
            return eliminated;
        }
        return switch (participant.team()) {
            case DEFENDERS -> defenders;
            case ATTACKERS -> attackers;
            case SPECTATOR -> spectators;
        };
    }

    private static Team ensureTeam(Scoreboard board, String name, NamedTextColor color) {
        Team team = board.getTeam(name);
        if (team == null) {
            team = board.registerNewTeam(name);
        }
        team.color(color);
        return team;
    }

    private static void clearEntries(Team... teams) {
        for (Team team : teams) {
            for (String entry : team.getEntries()) {
                team.removeEntry(entry);
            }
        }
    }
}