package br.ufs.sigea.auth.service;

import br.ufs.sigea.user.domain.User;
import br.ufs.sigea.user.domain.UserRole;
import br.ufs.sigea.user.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthUserCacheServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AuthUserCacheService authUserCacheService;

    @Test
    @DisplayName("Deve normalizar e-mail em minúsculas e buscar usuário no repositório")
    void shouldNormalizeEmailAndFindUser() {
        User user = User.builder()
                .id(UUID.randomUUID())
                .email("docente@academico.ufs.br")
                .fullName("Docente Teste")
                .role(UserRole.PROFESSOR)
                .isActive(true)
                .build();

        when(userRepository.findByEmailIgnoreCase("docente@academico.ufs.br")).thenReturn(Optional.of(user));

        Optional<User> result = authUserCacheService.findByEmail("  DOCENTE@Academico.UFS.BR  ");

        assertThat(result).contains(user);
        verify(userRepository).findByEmailIgnoreCase("docente@academico.ufs.br");
    }

    @Test
    @DisplayName("Deve retornar Optional.empty sem consultar banco quando e-mail for nulo ou em branco")
    void shouldReturnEmptyWhenEmailIsNullOrBlank() {
        assertThat(authUserCacheService.findByEmail(null)).isEmpty();
        assertThat(authUserCacheService.findByEmail("   ")).isEmpty();
        verifyNoInteractions(userRepository);
    }

    @Test
    @DisplayName("Deve executar método de evicção sem falhas")
    void shouldEvictByEmailWithoutErrors() {
        authUserCacheService.evictByEmail("docente@academico.ufs.br");
        verifyNoInteractions(userRepository);
    }
}
