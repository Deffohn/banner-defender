package fr.deffohn.bannerdefender.domain.spawn;

import fr.deffohn.bannerdefender.domain.model.LocationPos;

import java.util.List;

public sealed interface AttackerSpawnRepartition
        permits ListAttackerSpawns, DonutAttackerSpawns {

    boolean isConfigured();

    boolean hasEnoughSpawns(int attackerCount);

    List<LocationPos> planSpawns(int attackerCount);
}