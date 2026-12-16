package br.ufs.sigea.academic.activity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Detalhe de comparação por gatilho na análise de concordância diagnóstica com o Padrão-Ouro IHI-GTT.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Item detalhado da comparação entre gatilhos submetidos e o padrão-ouro")
public class TriggerConcordanceItemDTO {

    @Schema(description = "Código do gatilho clínico IHI-GTT", example = "M5")
    private String triggerCode;

    @Schema(description = "Gravidade NCC MERP esperada no padrão-ouro (nulo se falso positivo)", example = "F")
    private String expectedSeverityCode;

    @Schema(description = "Gravidade NCC MERP atribuída pelo discente (nulo se falso negativo)", example = "F")
    private String submittedSeverityCode;

    @Schema(description = "Indica se a categoria de gravidade NCC MERP coincidiu exatamente", example = "true")
    private boolean severityMatched;

    @Schema(description = "Justificativa clínica de referência registrada no gabarito (se houver)")
    private String clinicalRationale;
}
