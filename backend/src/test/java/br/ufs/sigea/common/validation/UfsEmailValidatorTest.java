package br.ufs.sigea.common.validation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UfsEmailValidatorTest {

    private UfsEmailValidator validator;

    @BeforeEach
    void setUp() {
        validator = new UfsEmailValidator();
        validator.initialize(null);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "matheus.araujo@academico.ufs.br",
            "ana.waleska@academico.ufs.br",
            "gilton@academico.ufs.br",
            "aluno123@academico.ufs.br",
            "USER.NAME+TAG@ACADEMICO.UFS.BR"
    })
    @DisplayName("Deve validar e-mails com domínio @academico.ufs.br com sucesso")
    void shouldValidateValidUfsEmails(String email) {
        assertTrue(validator.isValid(email, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "usuario@gmail.com",
            "usuario@ufs.br",
            "usuario@dcomp.ufs.br",
            "usuario@academico.ufs.br.com",
            "@academico.ufs.br",
            "usuario@",
            "usuario@academico@ufs.br"
    })
    @DisplayName("Deve rejeitar e-mails com domínios diferentes de @academico.ufs.br")
    void shouldRejectInvalidDomainEmails(String email) {
        assertFalse(validator.isValid(email, null));
    }

    @Test
    @DisplayName("Deve rejeitar e-mail nulo")
    void shouldRejectNullEmail() {
        assertFalse(validator.isValid(null, null));
    }

    @Test
    @DisplayName("Deve rejeitar e-mail em branco")
    void shouldRejectEmptyEmail() {
        assertFalse(validator.isValid("", null));
        assertFalse(validator.isValid("   ", null));
    }

    @Test
    @DisplayName("Deve suportar múltiplos domínios configuráveis com normalização de @ e case")
    void shouldValidateConfiguredMultipleDomains() {
        UfsEmailValidator customValidator = new UfsEmailValidator("@academico.ufs.br, ufs.br, , @EBSERH.GOV.BR, ufs.br");

        assertEquals(
                java.util.List.of("@academico.ufs.br", "@ufs.br", "@ebserh.gov.br"),
                customValidator.getAllowedDomains()
        );
        assertTrue(customValidator.isValid("discente@academico.ufs.br", null));
        assertTrue(customValidator.isValid("docente@ufs.br", null));
        assertTrue(customValidator.isValid("preceptor@ebserh.gov.br", null));
        assertFalse(customValidator.isValid("externo@gmail.com", null));
        assertFalse(customValidator.isValid("spoof@academicoXufsXbr", null));
    }

    @Test
    @DisplayName("Deve aplicar @academico.ufs.br como fallback quando configuração for nula ou vazia")
    void shouldFallbackToDefaultDomainWhenConfigIsBlankOrInvalid() {
        assertEquals(java.util.List.of("@academico.ufs.br"), new UfsEmailValidator(null).getAllowedDomains());
        assertEquals(java.util.List.of("@academico.ufs.br"), new UfsEmailValidator("   ").getAllowedDomains());
        assertEquals(java.util.List.of("@academico.ufs.br"), new UfsEmailValidator(", , ").getAllowedDomains());
    }

    @Test
    @DisplayName("Deve ler propriedade sigea.security.allowed-email-domains no contexto Spring")
    void shouldBindAllowedDomainsFromSpringProperty() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.getEnvironment().getPropertySources().addFirst(new MapPropertySource(
                    "testProps",
                    Map.of("sigea.security.allowed-email-domains", "@academico.ufs.br,@ufs.br")
            ));
            context.refresh();

            UfsEmailValidator springValidator = context.getAutowireCapableBeanFactory().createBean(UfsEmailValidator.class);
            assertTrue(springValidator.isValid("prof@ufs.br", null));
            assertTrue(springValidator.isValid("aluno@academico.ufs.br", null));
            assertFalse(springValidator.isValid("outro@ebserh.gov.br", null));
        }
    }
}
