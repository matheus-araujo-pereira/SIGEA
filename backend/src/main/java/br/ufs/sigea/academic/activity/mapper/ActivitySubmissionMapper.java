package br.ufs.sigea.academic.activity.mapper;

import br.ufs.sigea.academic.activity.domain.ActivitySubmission;
import br.ufs.sigea.academic.activity.dto.SubmissionResponseDTO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

import java.time.Instant;

/**
 * Mapper MapStruct para conversão entre {@link ActivitySubmission} e {@link SubmissionResponseDTO}.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, imports = Instant.class)
public interface ActivitySubmissionMapper {

    /**
     * Converte uma submissão de atividade em DTO detalhado de resposta.
     *
     * @param submission Entidade de submissão
     * @return DTO de resposta correspondente
     */
    @Mapping(target = "activityId", source = "activity.id")
    @Mapping(target = "activityTitle", source = "activity.title")
    @Mapping(target = "activityDeadline", source = "activity.deadline")
    @Mapping(target = "isActivityExpired", expression = "java(submission.getActivity().getDeadline() != null && Instant.now().isAfter(submission.getActivity().getDeadline()))")
    @Mapping(target = "studentId", source = "student.id")
    @Mapping(target = "studentName", source = "student.fullName")
    @Mapping(target = "studentEmail", source = "student.email")
    @Mapping(target = "studentRegistrationNumber", source = "student.registrationNumber")
    @Mapping(target = "isGraded", expression = "java(submission.isGraded())")
    @Mapping(target = "isDraft", expression = "java(Boolean.TRUE.equals(submission.getIsDraft()))")
    @Mapping(target = "diagnosticConcordance", ignore = true)
    SubmissionResponseDTO toResponseDTO(ActivitySubmission submission);
}
