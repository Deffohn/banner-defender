package fr.deffohn.bannerdefender.domain.match.team;

import fr.deffohn.bannerdefender.domain.model.PlayerId;
import fr.deffohn.bannerdefender.domain.playeraction.PlayerGameAction;

import java.util.List;
import java.util.UUID;

public record ParticipantState(
        UUID playerId,
        TeamId team,
        boolean alive,
        boolean online,
        long noGhostDeathUntilEpochMillis,
        List<PlayerGameAction> pendingActions
) {
    public ParticipantState {
        pendingActions = List.copyOf(pendingActions);
    }

    public static ParticipantState from(Participant participant) {
        return new ParticipantState(
                participant.id().value(),
                participant.team(),
                participant.alive(),
                participant.online(),
                participant.noGhostDeathUntilEpochMillis(),
                participant.pendingActions()
        );
    }

    public Participant toParticipant() {
        Participant participant = new Participant(PlayerId.of(playerId));
        participant.setTeam(team);
        participant.setAlive(alive);
        participant.setOnline(online);
        participant.setNoGhostDeathUntilEpochMillis(noGhostDeathUntilEpochMillis);
        participant.replacePendingActions(pendingActions);
        return participant;
    }
}