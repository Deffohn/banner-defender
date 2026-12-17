package fr.deffohn.bannerdefender.paper.ui.hud;

import fr.deffohn.bannerdefender.domain.display.VictoryMessage;
import fr.deffohn.bannerdefender.domain.display.VictoryMessages;
import fr.deffohn.bannerdefender.domain.model.MainPhase;
import fr.deffohn.bannerdefender.domain.match.phase.GamePhase;
import fr.deffohn.bannerdefender.domain.match.Match;
import fr.deffohn.bannerdefender.domain.match.state.MatchSnapshot;
import fr.deffohn.bannerdefender.domain.match.outcome.Winner;
import fr.deffohn.bannerdefender.paper.config.PluginConfig;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;

import java.util.Optional;

public final class ScoreboardRenderer {
    private final Scoreboard board;
    private final PluginConfig config;
    private Objective objective;

    public ScoreboardRenderer(PluginConfig config) {
        this.config = config;
        this.board = Bukkit.getScoreboardManager().getNewScoreboard();
    }

    public void render(MatchSnapshot snapshot, Match match) {
        if (objective != null) {
            objective.unregister();
        }
        objective = board.registerNewObjective(
                "bannerdefender",
                Criteria.DUMMY,
                Component.text("Banner Defender", NamedTextColor.GOLD)
        );
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        setLine(7, "Main: " + snapshot.mainPhase().name());
        setLine(6, gameLine(snapshot));
        setLine(5, "Defenders: " + snapshot.aliveDefenders());
        setLine(4, "Attackers: " + snapshot.aliveAttackers());
        setLine(3, timerLine(snapshot));
        setLine(2, "PvP: " + (snapshot.pvpEnabled() ? "on" : "off"));
        if (snapshot.winner() != Winner.NONE) {
            VictoryMessage victory = VictoryMessages.forOutcome(
                    snapshot.winner(),
                    snapshot.winReason(),
                    Optional.ofNullable(snapshot.individualVictor())
            );
            setLine(1, VictoryDisplayRenderer.scoreboardLine(config, match, victory));
        }
        NametagTeams.apply(board, match);
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.setScoreboard(board);
        }
    }

    public Scoreboard board() {
        return board;
    }

    private void setLine(int score, String text) {
        objective.getScore(trim(text)).setScore(score);
    }

    private static String gameLine(MatchSnapshot snapshot) {
        if (snapshot.gamePhase() == null) {
            return "Game: -";
        }
        return "Game: " + snapshot.gamePhase().name();
    }

    private static String timerLine(MatchSnapshot snapshot) {
        if (snapshot.matchPaused()) {
            return "PAUSED";
        }
        if (snapshot.mainPhase() == MainPhase.LOBBY) {
            return "Waiting";
        }
        if (snapshot.mainPhase() == MainPhase.STARTING) {
            return "Start: " + snapshot.startingCountdownRemaining() + "s";
        }
        if (snapshot.mainPhase() == MainPhase.ENDINGGAME) {
            return "Ended";
        }
        if (snapshot.gamePhase() == GamePhase.LANDING) {
            return "Prep in: " + snapshot.landingRemaining() + "s";
        }
        if (snapshot.gamePhase() == GamePhase.PREPARATION) {
            return "Assault in: " + snapshot.assaultCountdownRemaining() + "s";
        }
        if (snapshot.gamePhase() == GamePhase.ASSAULT) {
            return "Time: " + snapshot.elapsedSeconds() + "s";
        }
        return "-";
    }

    private static String trim(String text) {
        if (text.length() <= 40) {
            return text;
        }
        return text.substring(0, 40);
    }
}