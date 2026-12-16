package br.ufs.sigea.academic.activity.service;

import br.ufs.sigea.academic.activity.domain.data.ExpectedTriggerData;
import br.ufs.sigea.academic.activity.domain.data.IdentifiedTriggerData;
import br.ufs.sigea.academic.activity.dto.DiagnosticConcordanceDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DiagnosticConcordanceCalculatorTest {

    private final DiagnosticConcordanceCalculator calculator = new DiagnosticConcordanceCalculator();

    @Test
    @DisplayName("Deve normalizar expectedTriggers removendo nulos, vazios e duplicados")
    void shouldNormalizeExpectedTriggers() {
        assertThat(calculator.normalizeExpectedTriggers(null)).isNull();
        assertThat(calculator.normalizeExpectedTriggers(List.of())).isNull();

        List<ExpectedTriggerData> onlyBlank = Arrays.asList(
                null,
                ExpectedTriggerData.builder().triggerCode("   ").expectedSeverityCode("f").build(),
                ExpectedTriggerData.builder().triggerCode(null).expectedSeverityCode("e").build()
        );
        assertThat(calculator.normalizeExpectedTriggers(onlyBlank)).isNull();

        List<ExpectedTriggerData> mixed = List.of(
                ExpectedTriggerData.builder().triggerCode(" m5 ").expectedSeverityCode(" f ").clinicalRationale("  Nefrotoxicidade  ").build(),
                ExpectedTriggerData.builder().triggerCode("M5").expectedSeverityCode("e").clinicalRationale("Duplicado").build(),
                ExpectedTriggerData.builder().triggerCode("c7").expectedSeverityCode(null).clinicalRationale("   ").build()
        );
        List<ExpectedTriggerData> normalized = calculator.normalizeExpectedTriggers(mixed);
        assertThat(normalized).hasSize(2);
        assertThat(normalized.get(0).getTriggerCode()).isEqualTo("M5");
        assertThat(normalized.get(0).getExpectedSeverityCode()).isEqualTo("F");
        assertThat(normalized.get(0).getClinicalRationale()).isEqualTo("Nefrotoxicidade");
        assertThat(normalized.get(1).getTriggerCode()).isEqualTo("C7");
        assertThat(normalized.get(1).getExpectedSeverityCode()).isNull();
        assertThat(normalized.get(1).getClinicalRationale()).isNull();
    }

    @Test
    @DisplayName("Deve retornar null quando não houver gabarito válido configurado")
    void shouldReturnNullWhenNoValidExpectedTriggers() {
        assertThat(calculator.calculate(null, List.of())).isNull();
        assertThat(calculator.calculate(List.of(), List.of())).isNull();
        assertThat(calculator.calculate(
                Arrays.asList(null, ExpectedTriggerData.builder().triggerCode("  ").build()),
                List.of(IdentifiedTriggerData.builder().triggerCode("M5").build())
        )).isNull();
    }

    @Test
    @DisplayName("Deve calcular 100% de concordância quando todos os gatilhos e gravidades coincidirem")
    void shouldCalculatePerfectConcordance() {
        List<ExpectedTriggerData> expected = List.of(
                ExpectedTriggerData.builder().triggerCode("m5").expectedSeverityCode("f").clinicalRationale("Creatinina 4.2").build(),
                ExpectedTriggerData.builder().triggerCode("C7").expectedSeverityCode("E").clinicalRationale("Queda sem fratura").build()
        );
        List<IdentifiedTriggerData> submitted = List.of(
                IdentifiedTriggerData.builder().triggerCode("M5").harmSeverityLetter("F").build(),
                IdentifiedTriggerData.builder().triggerCode("c7").harmSeverityLetter("e").build()
        );

        DiagnosticConcordanceDTO result = calculator.calculate(expected, submitted);

        assertThat(result).isNotNull();
        assertThat(result.getExpectedCount()).isEqualTo(2);
        assertThat(result.getSubmittedCount()).isEqualTo(2);
        assertThat(result.getTruePositiveCount()).isEqualTo(2);
        assertThat(result.getFalsePositiveCount()).isZero();
        assertThat(result.getFalseNegativeCount()).isZero();
        assertThat(result.getSeverityMatchCount()).isEqualTo(2);
        assertThat(result.getSeverityConcordancePercent()).isEqualTo(100.0);
        assertThat(result.getPrecisionPercent()).isEqualTo(100.0);
        assertThat(result.getRecallPercent()).isEqualTo(100.0);
        assertThat(result.getF1ScorePercent()).isEqualTo(100.0);
    }

    @Test
    @DisplayName("Deve calcular TP, FP, FN, divergência de gravidade e métricas em cenário misto")
    void shouldCalculateMixedConcordance() {
        List<ExpectedTriggerData> expected = List.of(
                ExpectedTriggerData.builder().triggerCode("M5").expectedSeverityCode("F").clinicalRationale("Lesão renal").build(),
                ExpectedTriggerData.builder().triggerCode("C7").expectedSeverityCode("E").clinicalRationale("Queda").build(),
                ExpectedTriggerData.builder().triggerCode("S1").expectedSeverityCode(null).clinicalRationale("").build(),
                ExpectedTriggerData.builder().triggerCode("M1").expectedSeverityCode("F").clinicalRationale("Antídoto").build()
        );
        List<IdentifiedTriggerData> submitted = Arrays.asList(
                null,
                IdentifiedTriggerData.builder().triggerCode("  ").harmSeverityLetter("E").build(),
                IdentifiedTriggerData.builder().triggerCode("M5").harmSeverityLetter("F").build(),
                IdentifiedTriggerData.builder().triggerCode("S1").harmSeverityLetter("E").build(),
                IdentifiedTriggerData.builder().triggerCode("M1").harmSeverityLetter("E").build(),
                IdentifiedTriggerData.builder().triggerCode("E1").harmSeverityLetter("H").build()
        );

        DiagnosticConcordanceDTO result = calculator.calculate(expected, submitted);

        assertThat(result).isNotNull();
        assertThat(result.getExpectedCount()).isEqualTo(4);
        assertThat(result.getSubmittedCount()).isEqualTo(4);
        assertThat(result.getTruePositiveCount()).isEqualTo(3);
        assertThat(result.getFalsePositiveCount()).isEqualTo(1);
        assertThat(result.getFalseNegativeCount()).isEqualTo(1);
        assertThat(result.getSeverityMatchCount()).isEqualTo(1);
        assertThat(result.getSeverityConcordancePercent()).isEqualTo(33.33);
        assertThat(result.getPrecisionPercent()).isEqualTo(75.0);
        assertThat(result.getRecallPercent()).isEqualTo(75.0);
        assertThat(result.getF1ScorePercent()).isEqualTo(75.0);

        assertThat(result.getTruePositives()).hasSize(3);
        assertThat(result.getTruePositives().get(0).isSeverityMatched()).isTrue();
        assertThat(result.getTruePositives().get(1).isSeverityMatched()).isFalse();
        assertThat(result.getTruePositives().get(2).isSeverityMatched()).isFalse();
        assertThat(result.getFalsePositives()).extracting("triggerCode").containsExactly("E1");
        assertThat(result.getFalseNegatives()).extracting("triggerCode").containsExactly("C7");
    }

    @Test
    @DisplayName("Deve tratar submissão nula/vazia e cenário sem acertos (0% sem divisão por zero)")
    void shouldHandleZeroTruePositivesAndNullSubmittedTriggers() {
        List<ExpectedTriggerData> expected = List.of(
                ExpectedTriggerData.builder().triggerCode("M5").expectedSeverityCode("F").build()
        );

        DiagnosticConcordanceDTO emptySubmitted = calculator.calculate(expected, null);
        assertThat(emptySubmitted).isNotNull();
        assertThat(emptySubmitted.getSubmittedCount()).isZero();
        assertThat(emptySubmitted.getTruePositiveCount()).isZero();
        assertThat(emptySubmitted.getFalseNegativeCount()).isEqualTo(1);
        assertThat(emptySubmitted.getPrecisionPercent()).isZero();
        assertThat(emptySubmitted.getRecallPercent()).isZero();
        assertThat(emptySubmitted.getF1ScorePercent()).isZero();
        assertThat(emptySubmitted.getSeverityConcordancePercent()).isZero();

        DiagnosticConcordanceDTO onlyFalsePositives = calculator.calculate(
                expected,
                List.of(IdentifiedTriggerData.builder().triggerCode("C1").harmSeverityLetter("E").build())
        );
        assertThat(onlyFalsePositives).isNotNull();
        assertThat(onlyFalsePositives.getTruePositiveCount()).isZero();
        assertThat(onlyFalsePositives.getFalsePositiveCount()).isEqualTo(1);
        assertThat(onlyFalsePositives.getFalseNegativeCount()).isEqualTo(1);
        assertThat(onlyFalsePositives.getPrecisionPercent()).isZero();
        assertThat(onlyFalsePositives.getRecallPercent()).isZero();
        assertThat(onlyFalsePositives.getF1ScorePercent()).isZero();
        assertThat(onlyFalsePositives.getSeverityConcordancePercent()).isZero();
    }
}
