package fr.deffohn.bannerdefender.domain.match.team;

public enum TeamId {
    DEFENDERS,
    ATTACKERS,
    SPECTATOR;

    public boolean isCombat() {
        return this == DEFENDERS || this == ATTACKERS;
    }
}
