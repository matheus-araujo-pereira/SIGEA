package br.ufs.sigea.common.ratelimit;

/**
 * Políticas de limitação de taxa (rate limiting) aplicadas aos endpoints críticos do SIGEA.
 */
public enum RateLimitPolicy {

    /** Proteção contra força bruta no endpoint de autenticação. */
    LOGIN("Muitas tentativas de login a partir deste endereço IP. Aguarde antes de tentar novamente."),

    /** Proteção contra abuso em endpoints de geração e exportação pesada de PDF e CSV. */
    EXPORT("Limite de exportações de relatórios excedido. Aguarde antes de solicitar um novo arquivo.");

    private final String exceededMessage;

    RateLimitPolicy(String exceededMessage) {
        this.exceededMessage = exceededMessage;
    }

    /**
     * Retorna a mensagem amigável devolvida no {@code ErrorResponse} quando o limite é atingido.
     *
     * @return Mensagem descritiva do bloqueio temporário
     */
    public String getExceededMessage() {
        return exceededMessage;
    }
}
