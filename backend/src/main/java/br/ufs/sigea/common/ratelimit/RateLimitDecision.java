package br.ufs.sigea.common.ratelimit;

/**
 * Resultado da avaliação de consumo de cota de requisições para um endereço IP e política.
 *
 * @param allowed           Indica se a requisição está autorizada a prosseguir
 * @param limit             Limite máximo configurado na janela atual
 * @param remaining         Quantidade restante de requisições permitidas na janela
 * @param retryAfterSeconds Tempo sugerido em segundos até a liberação da janela (quando bloqueada)
 */
public record RateLimitDecision(
        boolean allowed,
        int limit,
        int remaining,
        long retryAfterSeconds
) {
}
