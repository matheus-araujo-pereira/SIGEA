package br.ufs.sigea.academic.activity.repository;

import br.ufs.sigea.academic.activity.domain.ActivitySubmission;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repositório Spring Data JPA para gerenciamento de Submissões e Correções de Atividades.
 */
@Repository
public interface ActivitySubmissionRepository extends JpaRepository<ActivitySubmission, UUID> {

    Optional<ActivitySubmission> findByActivityIdAndStudentId(UUID activityId, UUID studentId);

    boolean existsByActivityIdAndStudentId(UUID activityId, UUID studentId);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"student", "activity"})
    Page<ActivitySubmission> findByActivityId(UUID activityId, Pageable pageable);

    List<ActivitySubmission> findByActivityId(UUID activityId);

    long countByActivityId(UUID activityId);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"student", "activity"})
    Page<ActivitySubmission> findByStudentId(UUID studentId, Pageable pageable);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"student", "activity", "activity.academicClass", "activity.academicClass.professor"})
    @Query("SELECT s FROM ActivitySubmission s WHERE s.id = :id")
    Optional<ActivitySubmission> findByIdWithDetails(@Param("id") UUID id);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"student", "activity", "activity.academicClass"})
    @Query("SELECT s FROM ActivitySubmission s WHERE s.activity.academicClass.id = :classId ORDER BY s.submissionDate ASC")
    List<ActivitySubmission> findByClassIdWithDetails(@Param("classId") UUID classId);

    /**
     * Busca apenas submissões efetivamente enviadas ({@code isDraft = false}) de uma turma,
     * excluindo rascunhos de auto-save dos indicadores epidemiológicos e relatórios.
     *
     * @param classId Identificador da turma acadêmica
     * @return Lista de submissões definitivas ordenadas por data de submissão
     */
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"student", "activity", "activity.academicClass"})
    @Query("SELECT s FROM ActivitySubmission s WHERE s.activity.academicClass.id = :classId AND s.isDraft = false ORDER BY s.submissionDate ASC")
    List<ActivitySubmission> findFinalByClassIdWithDetails(@Param("classId") UUID classId);

    @Query("SELECT s FROM ActivitySubmission s WHERE s.activity.academicClass.id = :classId")
    List<ActivitySubmission> findByClassId(@Param("classId") UUID classId);

    @Query("SELECT COUNT(s) FROM ActivitySubmission s WHERE s.activity.academicClass.id = :classId AND s.grade IS NULL")
    long countUngradedSubmissionsByClassId(@Param("classId") UUID classId);
}
