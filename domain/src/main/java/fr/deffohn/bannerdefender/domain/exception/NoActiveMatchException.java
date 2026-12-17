package fr.deffohn.bannerdefender.domain.exception;

public final class NoActiveMatchException extends DomainException {
    public NoActiveMatchException() {
        super("No match is active");
    }
}
