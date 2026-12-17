package fr.deffohn.bannerdefender.domain.port;

import fr.deffohn.bannerdefender.domain.model.LocationPos;

@FunctionalInterface
public interface AttackerSpawnSanitizer {
    AttackerSpawnSanitizer IDENTITY = planned -> planned;

    LocationPos sanitize(LocationPos planned);
}