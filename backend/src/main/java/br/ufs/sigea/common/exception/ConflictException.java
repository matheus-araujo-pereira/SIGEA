package br.ufs.sigea.common.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Exceção lançada quando ocorre conflito de versão ou de concorrência otimista
 * na atualização ou criação simultânea de um recurso (HTTP 409 Conflict).
 */
@ResponseStatus(HttpStatus.CONFLICT)
public class ConflictException extends RuntimeException {

    /**
     * Construtor com mensagem descritiva do conflito.
     *
     * @param message Mensagem de erro amigável
     */
    public ConflictException(String message) {
        super(message);
    }

    /**
     * Construtor com mensagem descritiva e causa original.
     *
     * @param message Mensagem de erro amigável
     * @param cause   Exceção raiz causadora
     */
    public ConflictException(String message, Throwable cause) {
        super(message, cause);
    }
}
