package fr.deffohn.bannerdefender.domain.repository;

import fr.deffohn.bannerdefender.domain.port.TimeProvider;

public final class SystemTimeProvider implements TimeProvider {
    @Override
    public long epochMillis() {
        return System.currentTimeMillis();
    }
}
