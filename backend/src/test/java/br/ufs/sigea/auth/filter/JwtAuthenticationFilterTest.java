package br.ufs.sigea.auth.filter;

import br.ufs.sigea.auth.service.AuthUserCacheService;
import br.ufs.sigea.auth.service.JwtTokenService;
import br.ufs.sigea.user.domain.User;
import br.ufs.sigea.user.domain.UserRole;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.io.IOException;
import java.util.Collections;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private JwtTokenService jwtTokenService;

    @Mock
    private AuthUserCacheService authUserCacheService;

    @Mock
    private FilterChain filterChain;

    @InjectMocks
    private JwtAuthenticationFilter filter;

    private User activeUser;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();

        activeUser = User.builder()
                .id(UUID.randomUUID())
                .fullName("Usuario Teste")
                .email("teste@academico.ufs.br")
                .role(UserRole.ADMIN)
                .isActive(true)
                .build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Deve autenticar com sucesso realizando parsing único do token Bearer válido")
    void shouldAuthenticateWhenValidBearerTokenProvided() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer valid.token.here");
        MockHttpServletResponse response = new MockHttpServletResponse();

        Claims claims = Jwts.claims().subject("teste@academico.ufs.br").build();
        when(jwtTokenService.parseValidClaims("valid.token.here")).thenReturn(Optional.of(claims));
        when(authUserCacheService.findByEmail("teste@academico.ufs.br")).thenReturn(Optional.of(activeUser));

        filter.doFilterInternal(request, response, filterChain);

        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
        assertEquals(activeUser, SecurityContextHolder.getContext().getAuthentication().getPrincipal());
        verify(jwtTokenService, times(1)).parseValidClaims("valid.token.here");
        verifyNoMoreInteractions(jwtTokenService);
        verify(filterChain).doFilter(request, response);
    }

    @Test
    @DisplayName("Deve ignorar quando email (subject) extraído for nulo")
    void shouldIgnoreWhenExtractedEmailIsNull() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer valid.token.here");
        MockHttpServletResponse response = new MockHttpServletResponse();

        Claims claimsWithoutSubject = Jwts.claims().build();
        when(jwtTokenService.parseValidClaims("valid.token.here")).thenReturn(Optional.of(claimsWithoutSubject));

        filter.doFilterInternal(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(authUserCacheService);
        verify(filterChain).doFilter(request, response);
    }

    @Test
    @DisplayName("Deve ignorar sem realizar parsing quando já houver autenticação presente no SecurityContext")
    void shouldIgnoreWhenAuthenticationAlreadyPresentInContext() throws ServletException, IOException {
        UsernamePasswordAuthenticationToken existingAuth =
                new UsernamePasswordAuthenticationToken("alreadyAuth", null, Collections.emptyList());
        SecurityContextHolder.getContext().setAuthentication(existingAuth);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer valid.token.here");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(request, response, filterChain);

        assertEquals(existingAuth, SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(jwtTokenService, authUserCacheService);
        verify(filterChain).doFilter(request, response);
    }

    @Test
    @DisplayName("Deve ignorar requisição sem cabeçalho Authorization")
    void shouldIgnoreRequestWithoutAuthorizationHeader() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(jwtTokenService, authUserCacheService);
        verify(filterChain).doFilter(request, response);
    }

    @Test
    @DisplayName("Deve ignorar cabeçalho Authorization sem prefixo Bearer")
    void shouldIgnoreNonBearerHeader() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Basic dXNlcjpwYXNz");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(jwtTokenService, authUserCacheService);
        verify(filterChain).doFilter(request, response);
    }

    @Test
    @DisplayName("Deve ignorar quando o token JWT for inválido")
    void shouldIgnoreWhenTokenInvalid() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer invalid.token");
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(jwtTokenService.parseValidClaims("invalid.token")).thenReturn(Optional.empty());

        filter.doFilterInternal(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(authUserCacheService);
        verify(filterChain).doFilter(request, response);
    }

    @Test
    @DisplayName("Deve ignorar quando usuário do token não é encontrado")
    void shouldIgnoreWhenUserNotFound() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer valid.token");
        MockHttpServletResponse response = new MockHttpServletResponse();

        Claims claims = Jwts.claims().subject("teste@academico.ufs.br").build();
        when(jwtTokenService.parseValidClaims("valid.token")).thenReturn(Optional.of(claims));
        when(authUserCacheService.findByEmail("teste@academico.ufs.br")).thenReturn(Optional.empty());

        filter.doFilterInternal(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain).doFilter(request, response);
    }

    @Test
    @DisplayName("Deve ignorar autenticação se o usuário estiver inativo")
    void shouldIgnoreWhenUserIsInactive() throws ServletException, IOException {
        activeUser.setIsActive(false);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer valid.token");
        MockHttpServletResponse response = new MockHttpServletResponse();

        Claims claims = Jwts.claims().subject("teste@academico.ufs.br").build();
        when(jwtTokenService.parseValidClaims("valid.token")).thenReturn(Optional.of(claims));
        when(authUserCacheService.findByEmail("teste@academico.ufs.br")).thenReturn(Optional.of(activeUser));

        filter.doFilterInternal(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain).doFilter(request, response);
    }
}
