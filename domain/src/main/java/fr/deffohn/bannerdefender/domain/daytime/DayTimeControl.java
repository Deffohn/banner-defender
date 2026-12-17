package fr.deffohn.bannerdefender.domain.daytime;

import fr.deffohn.bannerdefender.domain.model.MainPhase;

public final class DayTimeControl {
    private DayTimeControl() {
    }

  /**
   * Reconcile policy for the current main phase (no harsh time jumps during INGAME sub-phases).
   */
    public static DayTimeDirective forMainPhase(MainPhase mainPhase) {
        return switch (mainPhase) {
            case LOBBY, STARTING -> DayTimeDirective.fixedNoon();
            case INGAME -> DayTimeDirective.naturalFlow();
            case ENDINGGAME -> DayTimeDirective.freezeAtCurrent();
        };
    }

  /**
   * Apply when the main phase changes (e.g. first enter INGAME from STARTING sets dawn once).
   */
    public static DayTimeDirective forMainPhaseTransition(MainPhase from, MainPhase to) {
        if (to == MainPhase.INGAME && from != MainPhase.INGAME) {
            return DayTimeDirective.beginInGameAtDawn();
        }
        return forMainPhase(to);
    }
}