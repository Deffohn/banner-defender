package fr.deffohn.bannerdefender.paper.commands;

import fr.deffohn.bannerdefender.application.service.ApplicationServices;
import fr.deffohn.bannerdefender.domain.MatchResult;
import fr.deffohn.bannerdefender.domain.port.AttackerSpawnSanitizer;
import fr.deffohn.bannerdefender.domain.port.MatchRepository;
import fr.deffohn.bannerdefender.paper.config.PluginConfig;
import fr.deffohn.bannerdefender.paper.sideeffect.PaperEffectExecutor;

public record BdCommandContext(
        ApplicationServices services,
        PluginConfig config,
        PaperEffectExecutor effects,
        AttackerSpawnSanitizer attackerSpawnSanitizer,
        MatchRepository matches
) {
    public void apply(MatchResult result) {
        effects.apply(result.effects());
    }
}