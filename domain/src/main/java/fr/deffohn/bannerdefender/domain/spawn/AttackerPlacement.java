package fr.deffohn.bannerdefender.domain.spawn;

import fr.deffohn.bannerdefender.domain.model.LocationPos;
import fr.deffohn.bannerdefender.domain.model.PlayerId;

public record AttackerPlacement(PlayerId playerId, LocationPos location) {
}