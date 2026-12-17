package fr.deffohn.bannerdefender.domain.spawn;

import fr.deffohn.bannerdefender.domain.model.LocationPos;
import fr.deffohn.bannerdefender.domain.model.PlayerId;

import java.util.UUID;

public record AttackerPlacementState(UUID playerId, LocationPos location) {
    public static AttackerPlacementState from(AttackerPlacement placement) {
        return new AttackerPlacementState(placement.playerId().value(), placement.location());
    }

    public AttackerPlacement toPlacement() {
        return new AttackerPlacement(PlayerId.of(playerId), location);
    }
}