package br.ufs.sigea.academic.activity.domain.data;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * Procedimento cirúrgico ou invasivo no prontuário simulado.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ProcedureData implements Serializable {
    private String procedureName;

    @JsonAlias("details")
    private String description;

    private String date;
}
