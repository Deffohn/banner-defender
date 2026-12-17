package fr.deffohn.bannerdefender.domain.display;

import fr.deffohn.bannerdefender.domain.model.PlayerId;
import fr.deffohn.bannerdefender.domain.match.outcome.WinReason;
import fr.deffohn.bannerdefender.domain.match.outcome.Winner;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class VictoryMessagesTest {
    private static final PlayerId VICTOR = PlayerId.of(UUID.fromString("00000000-0000-0000-0000-000000000002"));

    @Test
    void bannerDestroyedWithBreakerUsesSoloAttackerKeys() {
        VictoryMessage message = VictoryMessages.forOutcome(
                Winner.ATTACKERS,
                WinReason.BANNER_DESTROYED,
                Optional.of(VICTOR)
        );
        assertThat(message.titleKey()).isEqualTo("victory-title-attacker-solo");
        assertThat(message.chatKey()).isEqualTo("victory-chat-attacker-banner");
        assertThat(message.args()).containsExactly(VICTOR);
    }

    @Test
    void bannerDestroyedWithoutBreakerStillDescribesSoloAttacker() {
        VictoryMessage message = VictoryMessages.forOutcome(
                Winner.ATTACKERS,
                WinReason.BANNER_DESTROYED,
                Optional.empty()
        );
        assertThat(message.titleKey()).isEqualTo("victory-title-attacker-solo-unknown");
        assertThat(message.chatKey()).isEqualTo("victory-chat-attacker-banner-unknown");
        assertThat(message.args()).isEmpty();
    }

    @Test
    void forcedAttackerVictoryMatchesSoloAttackerTitle() {
        VictoryMessage message = VictoryMessages.forOutcome(
                Winner.ATTACKERS,
                WinReason.FORCED_VICTORY,
                Optional.of(VICTOR)
        );
        assertThat(message.titleKey()).isEqualTo("victory-title-attacker-solo");
        assertThat(message.chatKey()).isEqualTo("victory-chat-attacker-forced");
    }
}