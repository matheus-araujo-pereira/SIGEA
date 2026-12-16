package br.ufs.sigea.academic.sus.repository;

/**
 * Projeção agregada para o sumário geral da Escala SUS, calculada diretamente no banco de dados
 * sem carregar entidades {@code SusEvaluation}, {@code User} ou {@code AcademicClass}.
 */
public interface SusGeneralMetricsProjection {

    /**
     * Quantidade total de avaliações SUS registradas no sistema.
     *
     * @return Total de avaliações
     */
    long getTotalEvaluations();

    /**
     * Média global dos escores SUS (0 a 100).
     *
     * @return Média do escore SUS ou {@code null} quando não há avaliações
     */
    Double getAverageScore();

    /**
     * Média da questão Q1 (1 a 5).
     *
     * @return Média de Q1
     */
    Double getAvgQ1();

    /**
     * Média da questão Q2 (1 a 5).
     *
     * @return Média de Q2
     */
    Double getAvgQ2();

    /**
     * Média da questão Q3 (1 a 5).
     *
     * @return Média de Q3
     */
    Double getAvgQ3();

    /**
     * Média da questão Q4 (1 a 5).
     *
     * @return Média de Q4
     */
    Double getAvgQ4();

    /**
     * Média da questão Q5 (1 a 5).
     *
     * @return Média de Q5
     */
    Double getAvgQ5();

    /**
     * Média da questão Q6 (1 a 5).
     *
     * @return Média de Q6
     */
    Double getAvgQ6();

    /**
     * Média da questão Q7 (1 a 5).
     *
     * @return Média de Q7
     */
    Double getAvgQ7();

    /**
     * Média da questão Q8 (1 a 5).
     *
     * @return Média de Q8
     */
    Double getAvgQ8();

    /**
     * Média da questão Q9 (1 a 5).
     *
     * @return Média de Q9
     */
    Double getAvgQ9();

    /**
     * Média da questão Q10 (1 a 5).
     *
     * @return Média de Q10
     */
    Double getAvgQ10();
}
