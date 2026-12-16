package br.ufs.sigea.common.ratelimit;

import br.ufs.sigea.common.dto.ErrorResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

/**
 * Filtro HTTP que aplica rate limiting por endereço IP nos endpoints de login e exportação
 * pesada de relatórios PDF/CSV, respeitando o cabeçalho {@code X-Forwarded-For} de proxies reversos.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RateLimitFilter extends OncePerRequestFilter {

    /** Nome do cabeçalho de encaminhamento utilizado por proxies como Vercel e Render. */
    public static final String X_FORWARDED_FOR_HEADER = "X-Forwarded-For";

    private static final String LOGIN_URI = "/api/auth/login";
    private static final String API_PREFIX = "/api/";
    private static final String PDF_SUFFIX = "/pdf";
    private static final String CSV_SUFFIX = "/csv";

    private final RateLimitService rateLimitService;
    private final ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws ServletException, IOException {
        RateLimitPolicy policy = resolvePolicy(request);
        if (policy == null) {
            filterChain.doFilter(request, response);
            return;
        }

        String clientIp = extractClientIp(request);
        RateLimitDecision decision = rateLimitService.tryConsume(policy, clientIp);
        if (!decision.allowed()) {
            log.warn("Rate limit excedido [policy={}, ip={}, path={}, retryAfter={}s]",
                    policy, clientIp, request.getRequestURI(), decision.retryAfterSeconds());
            writeTooManyRequestsResponse(request, response, policy, decision);
            return;
        }

        filterChain.doFilter(request, response);
    }

    RateLimitPolicy resolvePolicy(HttpServletRequest request) {
        String uri = request.getRequestURI();
        if (uri == null) {
            return null;
        }
        String method = request.getMethod();
        if ("POST".equalsIgnoreCase(method) && LOGIN_URI.equals(uri)) {
            return RateLimitPolicy.LOGIN;
        }
        if ("GET".equalsIgnoreCase(method)
                && uri.startsWith(API_PREFIX)
                && (uri.endsWith(PDF_SUFFIX) || uri.endsWith(CSV_SUFFIX))) {
            return RateLimitPolicy.EXPORT;
        }
        return null;
    }

    String extractClientIp(HttpServletRequest request) {
        String forwardedFor = request.getHeader(X_FORWARDED_FOR_HEADER);
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            int commaIndex = forwardedFor.indexOf(',');
            String firstIp = (commaIndex >= 0 ? forwardedFor.substring(0, commaIndex) : forwardedFor).trim();
            if (!firstIp.isEmpty()) {
                return firstIp;
            }
        }
        String remoteAddr = request.getRemoteAddr();
        return (remoteAddr != null && !remoteAddr.isBlank()) ? remoteAddr.trim() : "unknown";
    }

    private void writeTooManyRequestsResponse(
            HttpServletRequest request,
            HttpServletResponse response,
            RateLimitPolicy policy,
            RateLimitDecision decision) throws IOException {
        ErrorResponse errorResponse = ErrorResponse.builder()
                .success(false)
                .status(HttpStatus.TOO_MANY_REQUESTS.value())
                .error("Muitas Requisições")
                .message(policy.getExceededMessage())
                .path(request.getRequestURI())
                .timestamp(Instant.now())
                .build();

        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(decision.retryAfterSeconds()));
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(objectMapper.writeValueAsString(errorResponse));
    }
}
