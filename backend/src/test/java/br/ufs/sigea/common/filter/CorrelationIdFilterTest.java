package br.ufs.sigea.common.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.IOException;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CorrelationIdFilterTest {

    private final CorrelationIdFilter filter = new CorrelationIdFilter();

    @AfterEach
    void tearDown() {
        MDC.clear();
    }

    @Test
    @DisplayName("Deve gerar UUID curto quando X-Request-Id está ausente, propagar no MDC/header e limpar ao final")
    void shouldGenerateShortUuidWhenHeaderMissing() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/public/ping");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> mdcInsideChain = new AtomicReference<>();

        FilterChain chain = (req, res) -> mdcInsideChain.set(MDC.get(CorrelationIdFilter.MDC_REQUEST_ID_KEY));

        filter.doFilterInternal(request, response, chain);

        String generatedId = mdcInsideChain.get();
        assertThat(generatedId)
                .isNotNull()
                .hasSize(12)
                .matches("^[a-f0-9]{12}$");
        assertThat(response.getHeader(CorrelationIdFilter.REQUEST_ID_HEADER)).isEqualTo(generatedId);
        assertThat(MDC.get(CorrelationIdFilter.MDC_REQUEST_ID_KEY)).isNull();
    }

    @Test
    @DisplayName("Deve reutilizar X-Request-Id válido aplicando trim e propagar no MDC e resposta")
    void shouldReuseValidIncomingHeader() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/auth/login");
        request.addHeader(CorrelationIdFilter.REQUEST_ID_HEADER, "  vercel-req_42.a  ");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> mdcInsideChain = new AtomicReference<>();

        FilterChain chain = (req, res) -> mdcInsideChain.set(MDC.get(CorrelationIdFilter.MDC_REQUEST_ID_KEY));

        filter.doFilterInternal(request, response, chain);

        assertThat(mdcInsideChain.get()).isEqualTo("vercel-req_42.a");
        assertThat(response.getHeader(CorrelationIdFilter.REQUEST_ID_HEADER)).isEqualTo("vercel-req_42.a");
        assertThat(MDC.get(CorrelationIdFilter.MDC_REQUEST_ID_KEY)).isNull();
    }

    @Test
    @DisplayName("Deve substituir X-Request-Id em branco, inválido ou longo demais por UUID curto")
    void shouldReplaceInvalidOrBlankHeaders() {
        String fromBlank = filter.resolveRequestId("   ");
        String fromInjection = filter.resolveRequestId("abc\r\nFakeLog");
        String fromOversized = filter.resolveRequestId("a".repeat(65));

        assertThat(fromBlank).hasSize(12).matches("^[a-f0-9]{12}$");
        assertThat(fromInjection).hasSize(12).matches("^[a-f0-9]{12}$");
        assertThat(fromOversized).hasSize(12).matches("^[a-f0-9]{12}$");
    }

    @Test
    @DisplayName("Deve limpar o MDC no bloco finally mesmo quando a cadeia de filtros lança exceção")
    void shouldClearMdcEvenWhenFilterChainThrows() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/users");
        request.addHeader(CorrelationIdFilter.REQUEST_ID_HEADER, "req-err-01");
        MockHttpServletResponse response = new MockHttpServletResponse();

        FilterChain failingChain = (req, res) -> {
            assertThat(MDC.get(CorrelationIdFilter.MDC_REQUEST_ID_KEY)).isEqualTo("req-err-01");
            throw new ServletException("Falha simulada");
        };

        assertThatThrownBy(() -> filter.doFilterInternal(request, response, failingChain))
                .isInstanceOf(ServletException.class)
                .hasMessage("Falha simulada");

        assertThat(response.getHeader(CorrelationIdFilter.REQUEST_ID_HEADER)).isEqualTo("req-err-01");
        assertThat(MDC.get(CorrelationIdFilter.MDC_REQUEST_ID_KEY)).isNull();
    }
}
