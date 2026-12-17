package fr.deffohn.bannerdefender.domain.port;

@FunctionalInterface
public interface TimeProvider {
    long epochMillis();
}
