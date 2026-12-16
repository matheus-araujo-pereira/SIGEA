package br.ufs.sigea.academic.activity.domain.data;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * Nota de evolução médica ou de enfermagem no prontuário simulado.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class EvolutionNoteData implements Serializable {
    @JsonAlias("date")
    private String dateTime;

    @JsonAlias("role")
    private String professionalRole; // Ex: "Médico Plantonista", "Enfermeiro Assistencial"

    @JsonAlias("content")
    private String note;
}
