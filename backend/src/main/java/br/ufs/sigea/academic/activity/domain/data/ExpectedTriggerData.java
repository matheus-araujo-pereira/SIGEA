package br.ufs.sigea.academic.activity.domain.data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * Item do Gabarito Clínico Opcional (Padrão-Ouro IHI-GTT) configurado por docentes/administradores
 * para subsidiar a revisão de consenso e a análise de concordância diagnóstica.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(description = "Gatilho esperado no gabarito padrão-ouro IHI-GTT da atividade ou template")
public class ExpectedTriggerData implements Serializable {

    @NotBlank(message = "O código do gatilho esperado é obrigatório.")
    @Size(max = 10, message = "O código do gatilho não pode exceder 10 caracteres.")
    @Schema(description = "Código padronizado do gatilho IHI-GTT esperado", example = "M5")
    private String triggerCode;

    @NotBlank(message = "A gravidade NCC MERP esperada é obrigatória.")
    @Size(max = 5, message = "A gravidade esperada não pode exceder 5 caracteres.")
    @Schema(description = "Categoria de gravidade NCC MERP esperada (A a I)", example = "F")
    private String expectedSeverityCode;

    @Size(max = 1000, message = "A justificativa clínica de referência não pode exceder 1000 caracteres.")
    @Schema(description = "Justificativa clínica de referência para o consenso docente (opcional)")
    private String clinicalRationale;
}
