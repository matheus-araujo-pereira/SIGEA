package br.ufs.sigea.common.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Validador para garantir que o endereço eletrônico pertence a um dos domínios institucionais
 * permitidos (padrão estrito {@code @academico.ufs.br}, configurável via
 * {@code sigea.security.allowed-email-domains}).
 */
public class UfsEmailValidator implements ConstraintValidator<UfsEmail, String> {

    /** Domínio institucional padrão aplicado quando nenhuma lista customizada é fornecida. */
    public static final String DEFAULT_ALLOWED_DOMAIN = "@academico.ufs.br";

    private static final String LOCAL_PART_REGEX = "^[a-zA-Z0-9._%+-]+(?:";

    private final List<String> allowedDomains;
    private final Pattern pattern;

    /**
     * Constrói o validador utilizando exclusivamente o domínio institucional padrão {@code @academico.ufs.br}.
     */
    public UfsEmailValidator() {
        this(DEFAULT_ALLOWED_DOMAIN);
    }

    /**
     * Constrói o validador a partir da lista de domínios permitidos separados por vírgula.
     *
     * @param allowedEmailDomains Domínios institucionais permitidos (ex.: {@code @academico.ufs.br,@ufs.br})
     */
    @Autowired
    public UfsEmailValidator(
            @Value("${sigea.security.allowed-email-domains:@academico.ufs.br}") String allowedEmailDomains) {
        this.allowedDomains = parseDomains(allowedEmailDomains);
        this.pattern = compilePattern(this.allowedDomains);
    }

    /**
     * Retorna a lista imutável de domínios institucionais aceitos por esta instância.
     *
     * @return Lista de domínios normalizados com prefixo {@code @}
     */
    public List<String> getAllowedDomains() {
        return allowedDomains;
    }

    @Override
    public void initialize(UfsEmail constraintAnnotation) {
        // Inicialização via propriedade Spring/construtor
    }

    @Override
    public boolean isValid(String email, ConstraintValidatorContext context) {
        if (email == null || email.trim().isEmpty()) {
            return false;
        }
        return pattern.matcher(email.trim()).matches();
    }

    static List<String> parseDomains(String rawDomains) {
        if (rawDomains == null || rawDomains.isBlank()) {
            return List.of(DEFAULT_ALLOWED_DOMAIN);
        }
        List<String> parsed = Arrays.stream(rawDomains.split(","))
                .map(String::trim)
                .filter(token -> !token.isEmpty())
                .map(token -> token.toLowerCase(Locale.ROOT))
                .map(token -> token.startsWith("@") ? token : "@" + token)
                .distinct()
                .toList();
        return parsed.isEmpty() ? List.of(DEFAULT_ALLOWED_DOMAIN) : parsed;
    }

    static Pattern compilePattern(List<String> domains) {
        String domainAlternation = domains.stream()
                .map(Pattern::quote)
                .collect(Collectors.joining("|"));
        return Pattern.compile(LOCAL_PART_REGEX + domainAlternation + ")$", Pattern.CASE_INSENSITIVE);
    }
}
