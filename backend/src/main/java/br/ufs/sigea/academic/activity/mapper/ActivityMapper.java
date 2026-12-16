package br.ufs.sigea.academic.activity.mapper;

import br.ufs.sigea.academic.activity.domain.Activity;
import br.ufs.sigea.academic.activity.dto.ActivityDetailDTO;
import br.ufs.sigea.academic.activity.dto.ActivityResponseDTO;
import br.ufs.sigea.academic.activity.dto.SubmissionResponseDTO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

import java.time.Instant;

/**
 * Mapper MapStruct para conversões entre {@link Activity} e seus DTOs de listagem e detalhamento.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, imports = Instant.class)
public interface ActivityMapper {

    /**
     * Converte uma atividade em {@link ActivityResponseDTO}.
     *
     * @param activity        Entidade da atividade
     * @param submissionCount Quantidade de submissões registradas para a atividade
     * @return DTO resumido da atividade
     */
    @Mapping(target = "id", source = "activity.id")
    @Mapping(target = "classId", source = "activity.academicClass.id")
    @Mapping(target = "className", expression = "java(activity.getAcademicClass().getFormattedName())")
    @Mapping(target = "title", source = "activity.title")
    @Mapping(target = "description", source = "activity.description")
    @Mapping(target = "deadline", source = "activity.deadline")
    @Mapping(target = "isExpired", expression = "java(activity.getDeadline() != null && Instant.now().isAfter(activity.getDeadline()))")
    @Mapping(target = "submissionCount", source = "submissionCount")
    @Mapping(target = "createdAt", source = "activity.createdAt")
    ActivityResponseDTO toResponseDTO(Activity activity, int submissionCount);

    /**
     * Converte uma atividade em {@link ActivityDetailDTO} com eventual submissão do discente.
     *
     * @param activity          Entidade da atividade
     * @param submissionCount   Quantidade de submissões registradas para a atividade
     * @param studentSubmission Resolução prévia do estudante (opcional)
     * @return DTO detalhado da atividade
     */
    @Mapping(target = "id", source = "activity.id")
    @Mapping(target = "classId", source = "activity.academicClass.id")
    @Mapping(target = "className", expression = "java(activity.getAcademicClass().getFormattedName())")
    @Mapping(target = "title", source = "activity.title")
    @Mapping(target = "description", source = "activity.description")
    @Mapping(target = "clinicalCaseData", source = "activity.clinicalCaseData")
    @Mapping(target = "expectedTriggers", source = "activity.expectedTriggers")
    @Mapping(target = "deadline", source = "activity.deadline")
    @Mapping(target = "isExpired", expression = "java(activity.getDeadline() != null && Instant.now().isAfter(activity.getDeadline()))")
    @Mapping(target = "submissionCount", source = "submissionCount")
    @Mapping(target = "createdAt", source = "activity.createdAt")
    @Mapping(target = "studentSubmission", source = "studentSubmission")
    ActivityDetailDTO toDetailDTO(Activity activity, int submissionCount, SubmissionResponseDTO studentSubmission);
}
