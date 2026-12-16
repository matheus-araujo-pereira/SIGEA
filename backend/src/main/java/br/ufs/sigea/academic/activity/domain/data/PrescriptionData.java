package br.ufs.sigea.academic.activity.domain.data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * Prescrição medicamentosa e checagem de administração no prontuário simulado.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class PrescriptionData implements Serializable {
    private String medication;
    private String dosage;
    private String route;
    private String frequency;
    private String administrationCheck; // Ex: "Administrado às 14:00 por Enf. Cláudia"

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Boolean checked;
}
