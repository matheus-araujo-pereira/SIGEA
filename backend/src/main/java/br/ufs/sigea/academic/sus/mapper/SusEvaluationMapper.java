package br.ufs.sigea.academic.sus.mapper;

import br.ufs.sigea.academic.clazz.domain.AcademicClass;
import br.ufs.sigea.academic.sus.domain.SusEvaluation;
import br.ufs.sigea.academic.sus.dto.SusEvaluationCreateDTO;
import br.ufs.sigea.academic.sus.dto.SusEvaluationResponseDTO;
import br.ufs.sigea.user.domain.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

/**
 * Mapper MapStruct para conversões entre {@link SusEvaluation} e seus DTOs.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface SusEvaluationMapper {

    /**
     * Converte {@link SusEvaluation} em {@link SusEvaluationResponseDTO}.
     *
     * @param evaluation Entidade persistida de avaliação SUS
     * @return DTO de resposta
     */
    @Mapping(target = "studentId", source = "student.id")
    @Mapping(target = "studentName", source = "student.fullName")
    @Mapping(target = "studentEmail", source = "student.email")
    @Mapping(target = "studentRegistration", source = "student.registrationNumber")
    @Mapping(target = "academicClassId", source = "academicClass.id")
    @Mapping(target = "className", expression = "java(evaluation.getAcademicClass() != null ? evaluation.getAcademicClass().getFormattedName() : null)")
    SusEvaluationResponseDTO toResponseDTO(SusEvaluation evaluation);

    /**
     * Constrói uma nova entidade {@link SusEvaluation} a partir das respostas e métricas calculadas.
     *
     * @param dto             Respostas Likert e sugestões do estudante
     * @param student         Entidade do estudante avaliador
     * @param academicClass   Turma associada (opcional para avaliação global)
     * @param score           Escore SUS calculado (0 a 100)
     * @param adjectiveRating Classificação adjetiva de Bangor et al.
     * @param acceptability   Grau de aceitabilidade
     * @param gradeLevel      Conceito escolar equivalente
     * @return Entidade pronta para persistência
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "student", source = "student")
    @Mapping(target = "academicClass", source = "academicClass")
    @Mapping(target = "score", source = "score")
    @Mapping(target = "adjectiveRating", source = "adjectiveRating")
    @Mapping(target = "acceptability", source = "acceptability")
    @Mapping(target = "gradeLevel", source = "gradeLevel")
    @Mapping(target = "createdAt", ignore = true)
    SusEvaluation toEntity(
            SusEvaluationCreateDTO dto,
            User student,
            AcademicClass academicClass,
            double score,
            String adjectiveRating,
            String acceptability,
            String gradeLevel
    );
}
