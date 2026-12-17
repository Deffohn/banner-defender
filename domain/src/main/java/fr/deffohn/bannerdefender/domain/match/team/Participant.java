package fr.deffohn.bannerdefender.domain.match.team;

import fr.deffohn.bannerdefender.domain.model.PlayerId;
import fr.deffohn.bannerdefender.domain.playeraction.PlayerGameAction;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

public final class Participant {
    private final PlayerId id;
    private TeamId team;
    private boolean alive;
    private boolean online;
    private long noGhostDeathUntilEpochMillis;
    private final Deque<PlayerGameAction> pendingActions = new ArrayDeque<>();

    public Participant(PlayerId id) {
        this.id = Objects.requireNonNull(id, "id");
        this.team = TeamId.SPECTATOR;
        this.alive = true;
        this.online = true;
    }

    public PlayerId id() {
        return id;
    }

    public TeamId team() {
        return team;
    }

    public void setTeam(TeamId team) {
        this.team = Objects.requireNonNull(team, "team");
    }

    public boolean alive() {
        return alive;
    }

    public void setAlive(boolean alive) {
        this.alive = alive;
    }

    public boolean online() {
        return online;
    }

    public void setOnline(boolean online) {
        this.online = online;
    }

    public long noGhostDeathUntilEpochMillis() {
        return noGhostDeathUntilEpochMillis;
    }

    public void setNoGhostDeathUntilEpochMillis(long noGhostDeathUntilEpochMillis) {
        this.noGhostDeathUntilEpochMillis = Math.max(0L, noGhostDeathUntilEpochMillis);
    }

    public List<PlayerGameAction> pendingActions() {
        return List.copyOf(pendingActions);
    }

    public void enqueuePending(PlayerGameAction action) {
        pendingActions.addLast(Objects.requireNonNull(action, "action"));
    }

    public List<PlayerGameAction> drainPending() {
        List<PlayerGameAction> drained = new ArrayList<>(pendingActions.size());
        while (!pendingActions.isEmpty()) {
            drained.add(pendingActions.removeFirst());
        }
        return drained;
    }

    public void replacePendingActions(List<PlayerGameAction> actions) {
        pendingActions.clear();
        for (PlayerGameAction action : actions) {
            pendingActions.addLast(action);
        }
    }

    public boolean isNoGhostDeath(long epochMillis) {
        return noGhostDeathUntilEpochMillis > epochMillis;
    }

    public void clearNoGhostDeath() {
        noGhostDeathUntilEpochMillis = 0L;
    }
}