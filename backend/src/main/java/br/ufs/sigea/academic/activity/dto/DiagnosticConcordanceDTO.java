package br.ufs.sigea.academic.activity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Sumário quantitativo e qualitativo da concordância diagnóstica entre a auditoria discente
 * e o Gabarito Clínico Padrão-Ouro IHI-GTT (visível exclusivamente a docentes e administradores).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Análise de concordância diagnóstica com o Padrão-Ouro IHI-GTT")
public class DiagnosticConcordanceDTO {

    @Schema(description = "Total de gatilhos distintos no padrão-ouro", example = "2")
    private int expectedCount;

    @Schema(description = "Total de gatilhos distintos submetidos pelo discente", example = "2")
    private int submittedCount;

    @Schema(description = "Quantidade de Verdadeiros Positivos (gatilhos acertados)", example = "1")
    private int truePositiveCount;

    @Schema(description = "Quantidade de Falsos Positivos (gatilhos extras não previstos no gabarito)", example = "1")
    private int falsePositiveCount;

    @Schema(description = "Quantidade de Falsos Negativos (gatilhos do gabarito omitidos pelo aluno)", example = "1")
    private int falseNegativeCount;

    @Schema(description = "Quantidade de acertos exatos de gravidade NCC MERP entre os Verdadeiros Positivos", example = "1")
    private int severityMatchCount;

    @Schema(description = "Percentual de concordância na categoria de gravidade NCC MERP entre os acertos", example = "100.0")
    private double severityConcordancePercent;

    @Schema(description = "Precisão diagnóstica percentual: TP / (TP + FP) * 100", example = "50.0")
    private double precisionPercent;

    @Schema(description = "Sensibilidade (Recall) diagnóstica percentual: TP / (TP + FN) * 100", example = "50.0")
    private double recallPercent;

    @Schema(description = "F1-Score percentual da identificação de gatilhos", example = "50.0")
    private double f1ScorePercent;

    @Builder.Default
    @Schema(description = "Lista de gatilhos corretamente identificados (Verdadeiros Positivos)")
    private List<TriggerConcordanceItemDTO> truePositives = new ArrayList<>();

    @Builder.Default
    @Schema(description = "Lista de gatilhos extras submetidos pelo aluno (Falsos Positivos)")
    private List<TriggerConcordanceItemDTO> falsePositives = new ArrayList<>();

    @Builder.Default
    @Schema(description = "Lista de gatilhos do gabarito omitidos pelo aluno (Falsos Negativos)")
    private List<TriggerConcordanceItemDTO> falseNegatives = new ArrayList<>();
}
