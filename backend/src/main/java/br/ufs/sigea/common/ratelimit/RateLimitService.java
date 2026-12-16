package br.ufs.sigea.common.ratelimit;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;

/**
 * Serviço leve de limitação de taxa por endereço IP baseado em cache Caffeine com janela fixa.
 */
@Service
public class RateLimitService {

    private final RateLimitProperties properties;
    private final Clock clock;
    private final Cache<String, WindowCounter> counters;

    /**
     * Constrói o serviço utilizando o relógio padrão do sistema em UTC.
     *
     * @param properties Configurações de limites e janela
     */
    @Autowired
    public RateLimitService(RateLimitProperties properties) {
        this(properties, Clock.systemUTC());
    }

    RateLimitService(RateLimitProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
        long ttlSeconds = Math.max(properties.getWindowSeconds() * 2L, 60L);
        this.counters = Caffeine.newBuilder()
                .expireAfterAccess(Duration.ofSeconds(ttlSeconds))
                .maximumSize(properties.getMaxEntries())
                .build();
    }

    /**
     * Avalia e registra uma tentativa de requisição para a política e IP informados.
     *
     * @param policy   Política de proteção aplicável ao endpoint
     * @param clientIp Endereço IP de origem da requisição
     * @return Decisão indicando permissão ou bloqueio com tempo de espera
     */
    public RateLimitDecision tryConsume(RateLimitPolicy policy, String clientIp) {
        int limit = resolveLimit(policy);
        if (!properties.isEnabled()) {
            return new RateLimitDecision(true, limit, limit, 0L);
        }

        long nowMillis = clock.millis();
        long windowMillis = Math.max(1L, properties.getWindowSeconds()) * 1000L;
        String cacheKey = policy.name() + ":" + clientIp;
        WindowCounter counter = counters.get(cacheKey, key -> new WindowCounter(nowMillis));

        synchronized (counter) {
            if (nowMillis - counter.windowStartMillis >= windowMillis) {
                counter.windowStartMillis = nowMillis;
                counter.count = 0;
            }
            if (counter.count >= limit) {
                long remainingMillis = windowMillis - (nowMillis - counter.windowStartMillis);
                long retryAfterSeconds = Math.max(1L, (remainingMillis + 999L) / 1000L);
                return new RateLimitDecision(false, limit, 0, retryAfterSeconds);
            }
            counter.count++;
            return new RateLimitDecision(true, limit, limit - counter.count, 0L);
        }
    }

    private int resolveLimit(RateLimitPolicy policy) {
        if (policy == RateLimitPolicy.LOGIN) {
            return properties.getLoginMaxRequests();
        }
        return properties.getExportMaxRequests();
    }

    private static final class WindowCounter {
        private long windowStartMillis;
        private int count;

        private WindowCounter(long windowStartMillis) {
            this.windowStartMillis = windowStartMillis;
        }
    }
}
