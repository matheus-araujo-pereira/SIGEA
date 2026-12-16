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
 * Pacote consolidado das Ferramentas da Qualidade preenchidas na resolução da atividade.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class QualityToolsData implements Serializable {

    /** Versão atual do schema JSONB das ferramentas da qualidade. */
    public static final int CURRENT_SCHEMA_VERSION = 1;

    /**
     * Versão do schema JSONB para controle de retrocompatibilidade na desserialização.
     */
    @Builder.Default
    @JsonSetter(nulls = Nulls.SKIP)
    private Integer schemaVersion = CURRENT_SCHEMA_VERSION;

    @Builder.Default
    private IshikawaData ishikawa = new IshikawaData();

    @Builder.Default
    private List<GutItemData> gutItems = new ArrayList<>();

    @Builder.Default
    private List<FiveWTwoHItemData> fiveWTwoHItems = new ArrayList<>();

    @Builder.Default
    private PdcaData pdca = new PdcaData();

    @Builder.Default
    private SwotData swot = new SwotData();

    @Builder.Default
    private List<String> brainstormingNotes = new ArrayList<>();

    /**
     * Retorna a versão do schema JSONB, assumindo {@link #CURRENT_SCHEMA_VERSION} quando ausente ou nula.
     *
     * @return Versão do schema das ferramentas da qualidade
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
