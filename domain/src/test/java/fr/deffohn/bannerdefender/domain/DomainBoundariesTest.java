package fr.deffohn.bannerdefender.domain;

import fr.deffohn.bannerdefender.domain.match.MatchRules;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DomainBoundariesTest {
    @Test
    void domainClasspathDoesNotContainBukkit() {
        assertThatThrownBy(() -> Class.forName("org.bukkit.Bukkit"))
                .isInstanceOf(ClassNotFoundException.class);
        assertThatThrownBy(() -> Class.forName("io.papermc.paper.plugin.bootstrap.PluginBootstrap"))
                .isInstanceOf(ClassNotFoundException.class);
    }

    @Test
    void rulesRejectNegativeDurationsAndEmptyTeams() {
        assertThatThrownBy(() -> new MatchRules(-1, 0, 0, 0, 1, 1, true, false, 180, 40))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new MatchRules(0, 0, 0, 0, 0, 1, true, false, 180, 40))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(MatchRules.defaults().assaultDelaySeconds()).isEqualTo(60);
        assertThat(MatchRules.defaults().startingCountdownSeconds()).isEqualTo(10);
        assertThat(MatchRules.defaults().preparationDelaySeconds()).isEqualTo(45);
        assertThat(MatchRules.defaults().defenderPreventRespawnCountdownSeconds()).isEqualTo(180);
        assertThat(MatchRules.defaults().startingAbortOnlinePercent()).isEqualTo(40);
    }
}
