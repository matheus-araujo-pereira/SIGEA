package br.ufs.sigea.academic.sus.repository;

import br.ufs.sigea.academic.sus.domain.SusEvaluation;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repositório Spring Data JPA para a entidade SusEvaluation.
 */
@Repository
public interface SusEvaluationRepository extends JpaRepository<SusEvaluation, UUID> {

    @EntityGraph(attributePaths = {"student", "academicClass"})
    Optional<SusEvaluation> findByStudentIdAndAcademicClassId(UUID studentId, UUID academicClassId);

    @EntityGraph(attributePaths = {"student", "academicClass"})
    Optional<SusEvaluation> findByStudentIdAndAcademicClassIsNull(UUID studentId);

    boolean existsByStudentIdAndAcademicClassId(UUID studentId, UUID academicClassId);

    boolean existsByStudentIdAndAcademicClassIsNull(UUID studentId);

    @EntityGraph(attributePaths = {"student", "academicClass"})
    @Query("SELECT s FROM SusEvaluation s WHERE s.academicClass.id = :classId ORDER BY s.createdAt DESC")
    List<SusEvaluation> findByAcademicClassIdWithDetails(@Param("classId") UUID classId);

    @EntityGraph(attributePaths = {"student", "academicClass"})
    @Query("SELECT s FROM SusEvaluation s WHERE s.student.id = :studentId ORDER BY s.createdAt DESC")
    List<SusEvaluation> findByStudentIdWithDetails(@Param("studentId") UUID studentId);

    @EntityGraph(attributePaths = {"student", "academicClass"})
    @Query("SELECT s FROM SusEvaluation s ORDER BY s.createdAt DESC")
    List<SusEvaluation> findAllWithDetails();

    @Query("SELECT AVG(s.score) FROM SusEvaluation s WHERE s.academicClass.id = :classId")
    Double calculateAverageScoreByClassId(@Param("classId") UUID classId);

    @Query("SELECT AVG(s.score) FROM SusEvaluation s")
    Double calculateGlobalAverageScore();

    @Query("SELECT COUNT(s) FROM SusEvaluation s WHERE s.academicClass.id = :classId")
    long countByAcademicClassId(@Param("classId") UUID classId);

    /**
     * Calcula diretamente no banco de dados o total de avaliações, a média global de escore
     * e as médias das 10 questões da Escala SUS sem carregar entidades em memória.
     *
     * @return Projeção agregada com métricas globais da Escala SUS
     */
    @Query("SELECT COUNT(s) AS totalEvaluations, " +
           "AVG(s.score) AS averageScore, " +
           "AVG(s.q1) AS avgQ1, AVG(s.q2) AS avgQ2, AVG(s.q3) AS avgQ3, AVG(s.q4) AS avgQ4, AVG(s.q5) AS avgQ5, " +
           "AVG(s.q6) AS avgQ6, AVG(s.q7) AS avgQ7, AVG(s.q8) AS avgQ8, AVG(s.q9) AS avgQ9, AVG(s.q10) AS avgQ10 " +
           "FROM SusEvaluation s")
    SusGeneralMetricsProjection findGeneralAggregateMetrics();

    /**
     * Conta diretamente no banco de dados a quantidade de avaliações SUS agrupadas por
     * classificação adjetiva.
     *
     * @return Lista de projeções contendo a classificação adjetiva e sua contagem
     */
    @Query("SELECT s.adjectiveRating AS adjectiveRating, COUNT(s) AS count " +
           "FROM SusEvaluation s GROUP BY s.adjectiveRating")
    List<SusAdjectiveCountProjection> countByAdjectiveRating();
}
