package br.ufs.sigea.common.ratelimit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;

class RateLimitServiceTest {

    @Test
    @DisplayName("Deve permitir requisições dentro do limite de LOGIN, bloquear ao exceder e resetar após janela")
    void shouldEnforceLoginRateLimitAndResetWindow() {
        RateLimitProperties properties = new RateLimitProperties();
        properties.setEnabled(true);
        properties.setLoginMaxRequests(2);
        properties.setExportMaxRequests(5);
        properties.setWindowSeconds(60);
        properties.setMaxEntries(100);

        MutableClock clock = new MutableClock(1_000_000L);
        RateLimitService service = new RateLimitService(properties, clock);

        RateLimitDecision first = service.tryConsume(RateLimitPolicy.LOGIN, "203.0.113.10");
        assertThat(first.allowed()).isTrue();
        assertThat(first.limit()).isEqualTo(2);
        assertThat(first.remaining()).isEqualTo(1);
        assertThat(first.retryAfterSeconds()).isZero();

        clock.advanceMillis(15_200L);
        RateLimitDecision second = service.tryConsume(RateLimitPolicy.LOGIN, "203.0.113.10");
        assertThat(second.allowed()).isTrue();
        assertThat(second.remaining()).isZero();

        RateLimitDecision blocked = service.tryConsume(RateLimitPolicy.LOGIN, "203.0.113.10");
        assertThat(blocked.allowed()).isFalse();
        assertThat(blocked.limit()).isEqualTo(2);
        assertThat(blocked.remaining()).isZero();
        assertThat(blocked.retryAfterSeconds()).isEqualTo(45L);

        // Avança além do fim exato da janela para validar reset
        clock.advanceMillis(44_800L);
        RateLimitDecision afterReset = service.tryConsume(RateLimitPolicy.LOGIN, "203.0.113.10");
        assertThat(afterReset.allowed()).isTrue();
        assertThat(afterReset.remaining()).isEqualTo(1);
    }

    @Test
    @DisplayName("Deve isolar contadores por política (LOGIN vs EXPORT) e por endereço IP")
    void shouldIsolateCountersByPolicyAndIp() {
        RateLimitProperties properties = new RateLimitProperties();
        properties.setLoginMaxRequests(1);
        properties.setExportMaxRequests(2);
        properties.setWindowSeconds(60);

        MutableClock clock = new MutableClock(5_000_000L);
        RateLimitService service = new RateLimitService(properties, clock);

        assertThat(service.tryConsume(RateLimitPolicy.LOGIN, "10.0.0.1").allowed()).isTrue();
        assertThat(service.tryConsume(RateLimitPolicy.LOGIN, "10.0.0.1").allowed()).isFalse();

        // Mesmo IP ainda possui cota independente na política EXPORT
        assertThat(service.tryConsume(RateLimitPolicy.EXPORT, "10.0.0.1").allowed()).isTrue();
        assertThat(service.tryConsume(RateLimitPolicy.EXPORT, "10.0.0.1").allowed()).isTrue();
        assertThat(service.tryConsume(RateLimitPolicy.EXPORT, "10.0.0.1").allowed()).isFalse();

        // IP diferente não é afetado
        assertThat(service.tryConsume(RateLimitPolicy.LOGIN, "10.0.0.2").allowed()).isTrue();
    }

    @Test
    @DisplayName("Deve ignorar bloqueios quando rate limiting estiver desabilitado por propriedade")
    void shouldAlwaysAllowWhenDisabled() {
        RateLimitProperties properties = new RateLimitProperties();
        properties.setEnabled(false);
        properties.setLoginMaxRequests(1);

        RateLimitService service = new RateLimitService(properties);

        RateLimitDecision first = service.tryConsume(RateLimitPolicy.LOGIN, "198.51.100.7");
        RateLimitDecision second = service.tryConsume(RateLimitPolicy.LOGIN, "198.51.100.7");

        assertThat(first.allowed()).isTrue();
        assertThat(first.limit()).isEqualTo(1);
        assertThat(first.remaining()).isEqualTo(1);
        assertThat(second.allowed()).isTrue();
        assertThat(properties.getExportMaxRequests()).isEqualTo(20);
        assertThat(properties.getWindowSeconds()).isEqualTo(60);
        assertThat(properties.getMaxEntries()).isEqualTo(10_000L);
    }

    private static final class MutableClock extends Clock {
        private final AtomicLong currentMillis;

        private MutableClock(long initialMillis) {
            this.currentMillis = new AtomicLong(initialMillis);
        }

        private void advanceMillis(long deltaMillis) {
            currentMillis.addAndGet(deltaMillis);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return Instant.ofEpochMilli(currentMillis.get());
        }

        @Override
        public long millis() {
            return currentMillis.get();
        }
    }
}
