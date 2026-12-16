package br.ufs.sigea.common.ratelimit;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Propriedades externalizadas para configuração do rate limiting em memória via Caffeine.
 */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.rate-limit")
public class RateLimitProperties {

    /** Habilita ou desabilita a aplicação do rate limiting (útil em suítes de teste). */
    private boolean enabled = true;

    /** Limite de tentativas por janela para {@code POST /api/auth/login}. */
    private int loginMaxRequests = 15;

    /** Limite de requisições por janela para exportações pesadas em PDF/CSV. */
    private int exportMaxRequests = 20;

    /** Duração da janela deslizante fixa em segundos. */
    private long windowSeconds = 60;

    /** Quantidade máxima de chaves (IP + política) mantidas simultaneamente no cache Caffeine. */
    private long maxEntries = 10_000;
}
