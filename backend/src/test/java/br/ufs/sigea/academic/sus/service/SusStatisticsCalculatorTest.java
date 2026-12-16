package br.ufs.sigea.academic.sus.service;

import br.ufs.sigea.academic.sus.domain.SusEvaluation;
import br.ufs.sigea.academic.sus.dto.SusEvaluationCreateDTO;
import br.ufs.sigea.academic.sus.dto.SusEvaluationPreviewDTO;
import br.ufs.sigea.academic.sus.repository.SusAdjectiveCountProjection;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SusStatisticsCalculatorTest {

    private SusStatisticsCalculator calculator;

    @BeforeEach
    void setUp() {
        calculator = new SusStatisticsCalculator();
    }

    @Test
    @DisplayName("Deve calcular escore SUS segundo fórmula de Brooke (1996)")
    void shouldCalculateSusScore() {
        assertThat(calculator.calculateScore(1, 5, 1, 5, 1, 5, 1, 5, 1, 5)).isEqualTo(0.0);
        assertThat(calculator.calculateScore(5, 1, 5, 1, 5, 1, 5, 1, 5, 1)).isEqualTo(100.0);
        assertThat(calculator.calculateScore(3, 3, 3, 3, 3, 3, 3, 3, 3, 3)).isEqualTo(50.0);
        assertThat(calculator.calculateScore(4, 2, 4, 2, 4, 2, 4, 2, 4, 2)).isEqualTo(75.0);
    }

    @Test
    @DisplayName("Deve classificar adjetivo, aceitabilidade e conceito escolar em todos os limiares")
    void shouldClassifyScoreThresholds() {
        assertThat(calculator.calculateAdjectiveRating(85.0)).isEqualTo("Melhor Imaginável");
        assertThat(calculator.calculateAdjectiveRating(70.0)).isEqualTo("Bom");
        assertThat(calculator.calculateAdjectiveRating(50.0)).isEqualTo("Regular");
        assertThat(calculator.calculateAdjectiveRating(49.9)).isEqualTo("Pobre");

        assertThat(calculator.calculateAcceptability(70.0)).isEqualTo("Aceitável");
        assertThat(calculator.calculateAcceptability(50.0)).isEqualTo("Marginal");
        assertThat(calculator.calculateAcceptability(49.9)).isEqualTo("Inaceitável");

        assertThat(calculator.calculateGradeLevel(90.0)).isEqualTo("A");
        assertThat(calculator.calculateGradeLevel(80.0)).isEqualTo("B");
        assertThat(calculator.calculateGradeLevel(70.0)).isEqualTo("C");
        assertThat(calculator.calculateGradeLevel(60.0)).isEqualTo("D");
        assertThat(calculator.calculateGradeLevel(59.9)).isEqualTo("F");
    }

    @Test
    @DisplayName("Deve calcular pré-visualização psicométrica sem persistência")
    void shouldCalculatePreview() {
        SusEvaluationCreateDTO dto = SusEvaluationCreateDTO.builder()
                .q1(5).q2(1).q3(5).q4(1).q5(5).q6(1).q7(5).q8(1).q9(5).q10(1)
                .build();

        SusEvaluationPreviewDTO preview = calculator.calculatePreview(dto);

        assertThat(preview.score()).isEqualTo(100.0);
        assertThat(preview.adjectiveRating()).isEqualTo("Melhor Imaginável");
        assertThat(preview.acceptability()).isEqualTo("Aceitável");
        assertThat(preview.gradeLevel()).isEqualTo("A");
    }

    @Test
    @DisplayName("Deve calcular média, taxa de adesão, distribuição adjetiva e médias por questão")
    void shouldCalculateAggregateStatistics() {
        SusEvaluation e1 = SusEvaluation.builder()
                .q1(5).q2(1).q3(5).q4(1).q5(5).q6(1).q7(5).q8(1).q9(5).q10(1)
                .score(100.0)
                .adjectiveRating("Melhor Imaginável")
                .build();

        SusEvaluation e2 = SusEvaluation.builder()
                .q1(3).q2(3).q3(3).q4(3).q5(3).q6(3).q7(3).q8(3).q9(3).q10(3)
                .score(50.0)
                .adjectiveRating("Regular")
                .build();

        assertThat(calculator.calculateAverageScore(List.of())).isEqualTo(0.0);
        assertThat(calculator.calculateAverageScore(List.of(e1, e2))).isEqualTo(75.0);

        assertThat(calculator.calculateResponseRate(5, 0)).isEqualTo(0.0);
        assertThat(calculator.calculateResponseRate(1, 3)).isEqualTo(33.33);
        assertThat(calculator.calculateResponseRate(5, 2)).isEqualTo(100.0);

        Map<String, Long> dist = calculator.calculateDistribution(List.of(e1, e2));
        assertThat(dist)
                .containsEntry("Melhor Imaginável", 1L)
                .containsEntry("Bom", 0L)
                .containsEntry("Regular", 1L)
                .containsEntry("Pobre", 0L);

        assertThat(calculator.calculateQuestionAverages(List.of())).hasSize(10).containsOnly(0.0);

        List<Double> qAvgs = calculator.calculateQuestionAverages(List.of(e1, e2));
        assertThat(qAvgs).hasSize(10);
        assertThat(qAvgs.get(0)).isEqualTo(4.0);
        assertThat(qAvgs.get(1)).isEqualTo(2.0);

        SusAdjectiveCountProjection bomCount = mock(SusAdjectiveCountProjection.class);
        when(bomCount.getAdjectiveRating()).thenReturn("Bom");
        when(bomCount.getCount()).thenReturn(3L);
        Map<String, Long> distFromCounts = calculator.calculateDistributionFromCounts(List.of(bomCount));
        assertThat(distFromCounts)
                .containsEntry("Melhor Imaginável", 0L)
                .containsEntry("Bom", 3L)
                .containsEntry("Regular", 0L)
                .containsEntry("Pobre", 0L);

        assertThat(calculator.createZeroAverages()).hasSize(10).containsOnly(0.0);
        assertThat(calculator.roundTwoDecimals(66.666)).isEqualTo(66.67);
    }
}
