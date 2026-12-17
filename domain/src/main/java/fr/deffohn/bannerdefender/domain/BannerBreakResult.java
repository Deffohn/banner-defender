package fr.deffohn.bannerdefender.domain;

public record BannerBreakResult(Decision decision, MatchResult result) {
    public enum Decision {
        NOT_THE_BANNER,
        REJECTED,
        DESTROYED
    }

    public static BannerBreakResult ignored() {
        return new BannerBreakResult(Decision.NOT_THE_BANNER, MatchResult.empty());
    }
}
