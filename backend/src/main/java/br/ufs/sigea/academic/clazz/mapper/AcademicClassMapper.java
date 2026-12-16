package br.ufs.sigea.academic.clazz.mapper;

import br.ufs.sigea.academic.clazz.domain.AcademicClass;
import br.ufs.sigea.academic.clazz.dto.AcademicClassDetailDTO;
import br.ufs.sigea.academic.clazz.dto.AcademicClassResponseDTO;
import br.ufs.sigea.academic.clazz.dto.ClassStudentSummaryDTO;
import br.ufs.sigea.user.domain.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

import java.util.List;
import java.util.Set;

/**
 * Mapper MapStruct para conversões entre {@link AcademicClass} e seus DTOs de resposta.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface AcademicClassMapper {

    /**
     * Converte uma entidade {@link User} discente em resumo para exibição na turma.
     *
     * @param student Entidade do estudante matriculado
     * @return DTO resumido do estudante
     */
    ClassStudentSummaryDTO toStudentSummaryDTO(User student);

    /**
     * Converte um conjunto de estudantes em lista de resumos, tratando conjuntos nulos de forma segura.
     *
     * @param students Conjunto de estudantes matriculados
     * @return Lista de resumos de estudantes
     */
    default List<ClassStudentSummaryDTO> mapStudents(Set<User> students) {
        return students != null
                ? students.stream().map(this::toStudentSummaryDTO).toList()
                : List.of();
    }

    /**
     * Converte {@link AcademicClass} em {@link AcademicClassResponseDTO} com total de atividades.
     *
     * @param academicClass Entidade da turma acadêmica
     * @param activityCount Quantidade de atividades vinculadas à turma
     * @return DTO resumido da turma
     */
    @Mapping(target = "formattedName", expression = "java(academicClass.getFormattedName())")
    @Mapping(target = "professorId", source = "academicClass.professor.id")
    @Mapping(target = "professorName", source = "academicClass.professor.fullName")
    @Mapping(target = "professorEmail", source = "academicClass.professor.email")
    @Mapping(target = "studentCount", expression = "java(academicClass.getStudents() != null ? academicClass.getStudents().size() : 0)")
    @Mapping(target = "activityCount", source = "activityCount")
    AcademicClassResponseDTO toResponseDTO(AcademicClass academicClass, int activityCount);

    /**
     * Converte {@link AcademicClass} em {@link AcademicClassDetailDTO} com lista de estudantes e total de atividades.
     *
     * @param academicClass Entidade da turma acadêmica
     * @param activityCount Quantidade de atividades vinculadas à turma
     * @return DTO detalhado da turma
     */
    @Mapping(target = "formattedName", expression = "java(academicClass.getFormattedName())")
    @Mapping(target = "professorId", source = "academicClass.professor.id")
    @Mapping(target = "professorName", source = "academicClass.professor.fullName")
    @Mapping(target = "professorEmail", source = "academicClass.professor.email")
    @Mapping(target = "studentCount", expression = "java(academicClass.getStudents() != null ? academicClass.getStudents().size() : 0)")
    @Mapping(target = "activityCount", source = "activityCount")
    @Mapping(target = "students", expression = "java(mapStudents(academicClass.getStudents()))")
    AcademicClassDetailDTO toDetailDTO(AcademicClass academicClass, int activityCount);
}
