package br.ufs.sigea.academic.activity.domain.data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Estrutura de dados do prontuário simulado do caso clínico.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ClinicalCaseData implements Serializable {

    /** Versão atual do schema JSONB de casos clínicos. */
    public static final int CURRENT_SCHEMA_VERSION = 1;

    /**
     * Versão do schema JSONB para controle de retrocompatibilidade na desserialização.
     */
    @Builder.Default
    @JsonSetter(nulls = Nulls.SKIP)
    private Integer schemaVersion = CURRENT_SCHEMA_VERSION;

    private String patientName;
    private Integer age;
    private String gender;
    private String bed;
    private String admissionDate;
    
    /**
     * Quantidade de dias de internação (utilizado para o cálculo de EAs por 1.000 pacientes-dia).
     */
    @Builder.Default
    private Integer patientDays = 1;

    private String admissionNotes;

    @Builder.Default
    private List<EvolutionNoteData> evolutionNotes = new ArrayList<>();

    @Builder.Default
    private List<PrescriptionData> prescriptions = new ArrayList<>();

    @Builder.Default
    private List<LabExamData> labExams = new ArrayList<>();

    @Builder.Default
    private List<ProcedureData> procedures = new ArrayList<>();

    /**
     * Retorna a versão do schema JSONB, assumindo {@link #CURRENT_SCHEMA_VERSION} quando ausente ou nula.
     *
     * @return Versão do schema do prontuário simulado
     */
    public Integer getSchemaVersion() {
        return schemaVersion != null ? schemaVersion : CURRENT_SCHEMA_VERSION;
    }

    /**
     * Define a versão do schema JSONB, preservando {@link #CURRENT_SCHEMA_VERSION} caso nulo seja informado.
     *
     * @param schemaVersion Versão do schema
     */
    public void setSchemaVersion(Integer schemaVersion) {
        this.schemaVersion = schemaVersion != null ? schemaVersion : CURRENT_SCHEMA_VERSION;
    }
}
