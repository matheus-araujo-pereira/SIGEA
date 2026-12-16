package br.ufs.sigea.auth.service;

import br.ufs.sigea.common.config.CacheConfig;
import br.ufs.sigea.user.domain.User;
import br.ufs.sigea.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Bean Spring dedicado ao cache em memória (TTL curto) da busca de usuários por e-mail
 * utilizada no filtro de autenticação JWT, garantindo interceptação via proxy Spring AOP
 * e evicção imediata após alterações cadastrais ou de segurança.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthUserCacheService {

    private final UserRepository userRepository;

    /**
     * Busca um usuário pelo e-mail institucional utilizando cache curto indexado pela chave
     * normalizada em minúsculas ({@code email.trim().toLowerCase()}).
     * Resultados ausentes não são armazenados em cache.
     *
     * @param email Endereço de e-mail extraído do token JWT
     * @return Optional contendo o usuário encontrado, ou vazio se ausente/em branco
     */
    @Cacheable(
            cacheNames = CacheConfig.AUTH_USER_BY_EMAIL,
            key = "#email.trim().toLowerCase()",
            condition = "#email != null && !#email.isBlank()",
            unless = "#result == null"
    )
    @Transactional(readOnly = true)
    public Optional<User> findByEmail(String email) {
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }
        return userRepository.findByEmailIgnoreCase(email.trim().toLowerCase());
    }

    /**
     * Remove imediatamente do cache a entrada associada ao e-mail informado
     * (normalizado com {@code email.trim().toLowerCase()}).
     *
     * @param email Endereço de e-mail institucional do usuário afetado
     */
    @CacheEvict(
            cacheNames = CacheConfig.AUTH_USER_BY_EMAIL,
            key = "#email.trim().toLowerCase()",
            condition = "#email != null && !#email.isBlank()"
    )
    public void evictByEmail(String email) {
        log.debug("Evicção do cache de autenticação solicitada para e-mail.");
    }
}
