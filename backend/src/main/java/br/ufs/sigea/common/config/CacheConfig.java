package br.ufs.sigea.common.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.util.List;

/**
 * Configuração central de cache em memória (Spring Cache + Caffeine) do SIGEA.
 * Define regiões explícitas com TTLs e limites de tamanho calibrados para
 * catálogos clínicos de leitura frequente e consulta de autenticação JWT.
 */
@Configuration
@EnableCaching
public class CacheConfig {

    /** Região de cache para o catálogo de módulos clínicos IHI-GTT ativos. */
    public static final String GTT_MODULES_CATALOG = "gtt-modules-catalog";

    /** Região de cache para o catálogo de gatilhos clínicos IHI-GTT ativos (geral e por módulo). */
    public static final String GTT_TRIGGERS_CATALOG = "gtt-triggers-catalog";

    /** Região de cache para o guia educacional de gravidades de dano NCC MERP (A a I). */
    public static final String HARM_SEVERITIES_GUIDE = "harm-severities-guide";

    /** Região de cache curto para resolução de usuários por e-mail normalizado no filtro JWT. */
    public static final String AUTH_USER_BY_EMAIL = "auth-user-by-email";

    /** TTL padrão para catálogos clínicos de baixa mutabilidade. */
    static final Duration CLINICAL_CATALOG_TTL = Duration.ofMinutes(30);

    /** TTL curto para consultas de autenticação JWT por e-mail. */
    static final Duration AUTH_USER_TTL = Duration.ofSeconds(60);

    /**
     * Registra o gerenciador de caches Caffeine com políticas individuais por região.
     *
     * @return Instância configurada de {@link CacheManager}
     */
    @Bean
    public CacheManager cacheManager() {
        SimpleCacheManager cacheManager = new SimpleCacheManager();
        cacheManager.setCaches(List.of(
                buildCache(GTT_MODULES_CATALOG, CLINICAL_CATALOG_TTL, 20),
                buildCache(GTT_TRIGGERS_CATALOG, CLINICAL_CATALOG_TTL, 100),
                buildCache(HARM_SEVERITIES_GUIDE, CLINICAL_CATALOG_TTL, 20),
                buildCache(AUTH_USER_BY_EMAIL, AUTH_USER_TTL, 1000)
        ));
        return cacheManager;
    }

    private CaffeineCache buildCache(String name, Duration ttl, long maxSize) {
        return new CaffeineCache(name, Caffeine.newBuilder()
                .expireAfterWrite(ttl)
                .maximumSize(maxSize)
                .build());
    }
}
