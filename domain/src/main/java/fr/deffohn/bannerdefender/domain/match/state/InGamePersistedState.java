package fr.deffohn.bannerdefender.domain.match.state;

import fr.deffohn.bannerdefender.domain.match.MatchRules;
import fr.deffohn.bannerdefender.domain.match.clock.MatchClockState;
import fr.deffohn.bannerdefender.domain.match.phase.GamePhase;
import fr.deffohn.bannerdefender.domain.match.team.ParticipantState;
import fr.deffohn.bannerdefender.domain.spawn.AttackerPlacementState;

import java.util.List;

/**
 * Serializable in-progress match: only valid while main phase is {@code INGAME}.
 * Arena layout (spawns, banner, attacker list) comes from plugin config on restore.
 */
public record InGamePersistedState(
        MatchRules rules,
        GamePhase gamePhase,
        MatchClockState clock,
        boolean pvpEnabled,
        boolean matchPaused,
        List<ParticipantState> participants,
        List<AttackerPlacementState> attackerSpawnAssignments
) {
    public InGamePersistedState {
        if (gamePhase == null) {
            throw new IllegalArgumentException("gamePhase is required");
        }
        participants = List.copyOf(participants);
        attackerSpawnAssignments = List.copyOf(attackerSpawnAssignments);
    }
}