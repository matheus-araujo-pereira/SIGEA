package br.ufs.sigea.common.ratelimit;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RateLimitFilterTest {

    @Mock
    private RateLimitService rateLimitService;

    @Mock
    private FilterChain filterChain;

    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @Test
    @DisplayName("Deve permitir fluxo normal sem acionar RateLimitService em endpoints não protegidos")
    void shouldBypassUnprotectedEndpoints() throws ServletException, IOException {
        RateLimitFilter filter = new RateLimitFilter(rateLimitService, objectMapper);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/users");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        verifyNoInteractions(rateLimitService);
    }

    @Test
    @DisplayName("Deve permitir POST /api/auth/login quando dentro da cota extraindo primeiro IP de X-Forwarded-For")
    void shouldAllowLoginWithinLimitUsingXForwardedFor() throws ServletException, IOException {
        RateLimitFilter filter = new RateLimitFilter(rateLimitService, objectMapper);
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/auth/login");
        request.addHeader(RateLimitFilter.X_FORWARDED_FOR_HEADER, "203.0.113.50, 76.76.21.21");
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(rateLimitService.tryConsume(RateLimitPolicy.LOGIN, "203.0.113.50"))
                .thenReturn(new RateLimitDecision(true, 15, 14, 0L));

        filter.doFilterInternal(request, response, filterChain);

        verify(rateLimitService).tryConsume(RateLimitPolicy.LOGIN, "203.0.113.50");
        verify(filterChain).doFilter(request, response);
    }

    @Test
    @DisplayName("Deve retornar HTTP 429 com ErrorResponse e Retry-After quando limite de exportação é excedido")
    void shouldReturn429WithErrorResponseAndRetryAfterWhenExportLimitExceeded() throws ServletException, IOException {
        RateLimitFilter filter = new RateLimitFilter(rateLimitService, objectMapper);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/academic/classes/123/export/pdf");
        request.setRemoteAddr("198.51.100.22");
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(rateLimitService.tryConsume(RateLimitPolicy.EXPORT, "198.51.100.22"))
                .thenReturn(new RateLimitDecision(false, 20, 0, 37L));

        filter.doFilterInternal(request, response, filterChain);

        verifyNoInteractions(filterChain);
        assertThat(response.getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS.value());
        assertThat(response.getHeader(HttpHeaders.RETRY_AFTER)).isEqualTo("37");
        assertThat(response.getContentType()).startsWith("application/json");
        assertThat(response.getCharacterEncoding()).isEqualTo(StandardCharsets.UTF_8.name());

        JsonNode json = objectMapper.readTree(response.getContentAsString(StandardCharsets.UTF_8));
        assertThat(json.path("success").asBoolean()).isFalse();
        assertThat(json.path("status").asInt()).isEqualTo(429);
        assertThat(json.path("error").asText()).isEqualTo("Muitas Requisições");
        assertThat(json.path("message").asText()).isEqualTo(RateLimitPolicy.EXPORT.getExceededMessage());
        assertThat(json.path("path").asText()).isEqualTo("/api/academic/classes/123/export/pdf");
        assertThat(json.path("timestamp").asText()).isNotBlank();
    }

    @Test
    @DisplayName("Deve classificar corretamente todas as rotas protegidas e ignorar rotas não aplicáveis")
    void shouldResolvePoliciesAccurately() {
        RateLimitFilter filter = new RateLimitFilter(rateLimitService, objectMapper);

        assertThat(filter.resolvePolicy(new MockHttpServletRequest("POST", "/api/auth/login")))
                .isEqualTo(RateLimitPolicy.LOGIN);
        assertThat(filter.resolvePolicy(new MockHttpServletRequest("GET", "/api/auth/login"))).isNull();
        assertThat(filter.resolvePolicy(new MockHttpServletRequest("POST", "/api/users"))).isNull();

        assertThat(filter.resolvePolicy(new MockHttpServletRequest("GET", "/api/academic/submissions/1/export/pdf")))
                .isEqualTo(RateLimitPolicy.EXPORT);
        assertThat(filter.resolvePolicy(new MockHttpServletRequest("GET", "/api/reports/classes/1/research/csv")))
                .isEqualTo(RateLimitPolicy.EXPORT);
        assertThat(filter.resolvePolicy(new MockHttpServletRequest("GET", "/api/sus/csv")))
                .isEqualTo(RateLimitPolicy.EXPORT);
        assertThat(filter.resolvePolicy(new MockHttpServletRequest("DELETE", "/api/academic/submissions/1/pdf")))
                .isNull();
        assertThat(filter.resolvePolicy(new MockHttpServletRequest("GET", "/public/report.pdf"))).isNull();
        assertThat(filter.resolvePolicy(new MockHttpServletRequest("GET", "/api/users"))).isNull();

        jakarta.servlet.http.HttpServletRequest nullUriRequest = mock(jakarta.servlet.http.HttpServletRequest.class);
        when(nullUriRequest.getRequestURI()).thenReturn(null);
        assertThat(filter.resolvePolicy(nullUriRequest)).isNull();
    }

    @Test
    @DisplayName("Deve extrair IP do cliente considerando X-Forwarded-For simples, múltiplos IPs, vazio e remoteAddr")
    void shouldExtractClientIpAcrossAllEdgeCases() {
        RateLimitFilter filter = new RateLimitFilter(rateLimitService, objectMapper);

        MockHttpServletRequest singleForwarded = new MockHttpServletRequest();
        singleForwarded.addHeader(RateLimitFilter.X_FORWARDED_FOR_HEADER, " 192.0.2.1 ");
        assertThat(filter.extractClientIp(singleForwarded)).isEqualTo("192.0.2.1");

        MockHttpServletRequest blankForwarded = new MockHttpServletRequest();
        blankForwarded.addHeader(RateLimitFilter.X_FORWARDED_FOR_HEADER, "   ");
        blankForwarded.setRemoteAddr(" 127.0.0.1 ");
        assertThat(filter.extractClientIp(blankForwarded)).isEqualTo("127.0.0.1");

        MockHttpServletRequest emptyFirstSegment = new MockHttpServletRequest();
        emptyFirstSegment.addHeader(RateLimitFilter.X_FORWARDED_FOR_HEADER, ", 10.0.0.1");
        emptyFirstSegment.setRemoteAddr("10.0.0.2");
        assertThat(filter.extractClientIp(emptyFirstSegment)).isEqualTo("10.0.0.2");

        MockHttpServletRequest blankRemoteAddr = new MockHttpServletRequest();
        blankRemoteAddr.setRemoteAddr("   ");
        assertThat(filter.extractClientIp(blankRemoteAddr)).isEqualTo("unknown");

        jakarta.servlet.http.HttpServletRequest nullRemoteAddr = mock(jakarta.servlet.http.HttpServletRequest.class);
        when(nullRemoteAddr.getHeader(RateLimitFilter.X_FORWARDED_FOR_HEADER)).thenReturn(null);
        when(nullRemoteAddr.getRemoteAddr()).thenReturn(null);
        assertThat(filter.extractClientIp(nullRemoteAddr)).isEqualTo("unknown");
    }
}
