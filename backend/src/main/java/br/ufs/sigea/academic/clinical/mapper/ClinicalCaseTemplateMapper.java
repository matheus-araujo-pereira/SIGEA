package br.ufs.sigea.academic.clinical.mapper;

import br.ufs.sigea.academic.clinical.domain.ClinicalCaseTemplate;
import br.ufs.sigea.academic.clinical.dto.ClinicalCaseTemplateCreateDTO;
import br.ufs.sigea.academic.clinical.dto.ClinicalCaseTemplateResponseDTO;
import br.ufs.sigea.academic.clinical.dto.ClinicalCaseTemplateUpdateDTO;
import br.ufs.sigea.user.domain.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.MappingTarget;

/**
 * Mapper MapStruct para conversões entre {@link ClinicalCaseTemplate} e seus DTOs.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface ClinicalCaseTemplateMapper {

    /**
     * Resolve o nome de exibição do criador do modelo clínico para o DTO de resposta.
     *
     * @param template Entidade do modelo de caso clínico
     * @return Nome do criador, rótulo canônico do sistema ou "Não informado"
     */
    default String resolveCreatedByName(ClinicalCaseTemplate template) {
        if (template.getCreatedBy() != null) {
            return template.getCreatedBy().getFullName();
        }
        return template.isSystemTemplate() ? "Sistema SIGEA (Canônico)" : "Não informado";
    }

    /**
     * Converte {@link ClinicalCaseTemplate} em {@link ClinicalCaseTemplateResponseDTO}.
     *
     * @param template Entidade persistida
     * @return DTO de resposta
     */
    @Mapping(target = "isSystemTemplate", expression = "java(template.isSystemTemplate())")
    @Mapping(target = "createdByName", expression = "java(resolveCreatedByName(template))")
    @Mapping(target = "expectedTriggers", source = "expectedTriggers")
    ClinicalCaseTemplateResponseDTO toResponseDTO(ClinicalCaseTemplate template);

    /**
     * Converte {@link ClinicalCaseTemplateCreateDTO} em entidade {@link ClinicalCaseTemplate}.
     *
     * @param dto       Dados de entrada normalizados
     * @param createdBy Usuário criador associado
     * @return Entidade pronta para persistência
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "title", expression = "java(dto.getTitle().trim())")
    @Mapping(target = "description", expression = "java(dto.getDescription().trim())")
    @Mapping(target = "moduleCode", expression = "java(dto.getModuleCode().trim().toUpperCase())")
    @Mapping(target = "primaryTriggerCode", expression = "java(dto.getPrimaryTriggerCode().trim().toUpperCase())")
    @Mapping(target = "expectedSeverity", expression = "java(dto.getExpectedSeverity().trim().toUpperCase())")
    @Mapping(target = "clinicalCaseData", source = "dto.clinicalCaseData")
    @Mapping(target = "expectedTriggers", source = "dto.expectedTriggers")
    @Mapping(target = "isSystemTemplate", constant = "false")
    @Mapping(target = "createdBy", source = "createdBy")
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    ClinicalCaseTemplate toEntity(ClinicalCaseTemplateCreateDTO dto, User createdBy);

    /**
     * Atualiza os dados editáveis de um {@link ClinicalCaseTemplate} existente a partir do DTO.
     *
     * @param dto      Novos dados informados
     * @param template Entidade alvo da atualização
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "title", expression = "java(dto.getTitle().trim())")
    @Mapping(target = "description", expression = "java(dto.getDescription().trim())")
    @Mapping(target = "moduleCode", expression = "java(dto.getModuleCode().trim().toUpperCase())")
    @Mapping(target = "primaryTriggerCode", expression = "java(dto.getPrimaryTriggerCode().trim().toUpperCase())")
    @Mapping(target = "expectedSeverity", expression = "java(dto.getExpectedSeverity().trim().toUpperCase())")
    @Mapping(target = "clinicalCaseData", source = "clinicalCaseData")
    @Mapping(target = "expectedTriggers", source = "expectedTriggers")
    @Mapping(target = "systemTemplate", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateEntityFromDTO(ClinicalCaseTemplateUpdateDTO dto, @MappingTarget ClinicalCaseTemplate template);
}
