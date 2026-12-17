package fr.deffohn.bannerdefender.domain.daytime;

import fr.deffohn.bannerdefender.domain.model.MainPhase;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DayTimeControlTest {
    @Test
    void ingameReconcileDoesNotSetTime() {
        assertThat(DayTimeControl.forMainPhase(MainPhase.INGAME).setTimeTicks()).isEmpty();
        assertThat(DayTimeControl.forMainPhase(MainPhase.INGAME).daylightCycleEnabled()).isTrue();
    }

    @Test
    void lobbyAndStartingUseFixedNoon() {
        DayTimeDirective lobby = DayTimeControl.forMainPhase(MainPhase.LOBBY);
        assertThat(lobby.setTimeTicks()).hasValue(6000L);
        assertThat(lobby.daylightCycleEnabled()).isFalse();
    }

    @Test
    void enteringInGameFromStartingSetsDawnOnce() {
        DayTimeDirective transition = DayTimeControl.forMainPhaseTransition(MainPhase.STARTING, MainPhase.INGAME);
        assertThat(transition.setTimeTicks()).hasValue(0L);
        assertThat(transition.daylightCycleEnabled()).isTrue();
    }

    @Test
    void endingFreezesWithoutChangingTime() {
        DayTimeDirective ending = DayTimeControl.forMainPhase(MainPhase.ENDINGGAME);
        assertThat(ending.setTimeTicks()).isEmpty();
        assertThat(ending.daylightCycleEnabled()).isFalse();
    }
}