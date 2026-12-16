package br.ufs.sigea.academic.sus.service;

import br.ufs.sigea.academic.sus.domain.SusEvaluation;
import br.ufs.sigea.academic.sus.dto.SusEvaluationCreateDTO;
import br.ufs.sigea.academic.sus.dto.SusEvaluationPreviewDTO;
import br.ufs.sigea.academic.sus.repository.SusAdjectiveCountProjection;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Componente dedicado ao cálculo psicométrico da Escala SUS (Brooke, 1996; Bangor et al., 2008)
 * e às agregações estatísticas utilizadas nos painéis analíticos do SIGEA.
 */
@Component
public class SusStatisticsCalculator {

    /**
     * Calcula deterministicamente o escore SUS padronizado (0 a 100) com base nas 10 respostas (Brooke, 1996).
     *
     * @param q1  Item 1 (Positivo)
     * @param q2  Item 2 (Negativo)
     * @param q3  Item 3 (Positivo)
     * @param q4  Item 4 (Negativo)
     * @param q5  Item 5 (Positivo)
     * @param q6  Item 6 (Negativo)
     * @param q7  Item 7 (Positivo)
     * @param q8  Item 8 (Negativo)
     * @param q9  Item 9 (Positivo)
     * @param q10 Item 10 (Negativo)
     * @return Escore final entre 0.0 e 100.0
     */
    public double calculateScore(int q1, int q2, int q3, int q4, int q5,
                                 int q6, int q7, int q8, int q9, int q10) {
        int sum = (q1 - 1) + (5 - q2) + (q3 - 1) + (5 - q4) + (q5 - 1)
                + (5 - q6) + (q7 - 1) + (5 - q8) + (q9 - 1) + (5 - q10);
        return sum * 2.5;
    }

    /**
     * Determina a classificação adjetiva de usabilidade segundo Bangor et al. (2008).
     *
     * @param score Escore SUS (0 a 100)
     * @return Classificação descritiva
     */
    public String calculateAdjectiveRating(double score) {
        if (score >= 85.0) {
            return "Melhor Imaginável";
        } else if (score >= 70.0) {
            return "Bom";
        } else if (score >= 50.0) {
            return "Regular";
        } else {
            return "Pobre";
        }
    }

    /**
     * Determina o grau de aceitabilidade da interface do sistema.
     *
     * @param score Escore SUS (0 a 100)
     * @return Grau de aceitabilidade
     */
    public String calculateAcceptability(double score) {
        if (score >= 70.0) {
            return "Aceitável";
        } else if (score >= 50.0) {
            return "Marginal";
        } else {
            return "Inaceitável";
        }
    }

    /**
     * Determina o conceito escolar equivalente (Grade Scale).
     *
     * @param score Escore SUS (0 a 100)
     * @return Conceito (A, B, C, D ou F)
     */
    public String calculateGradeLevel(double score) {
        if (score >= 90.0) {
            return "A";
        } else if (score >= 80.0) {
            return "B";
        } else if (score >= 70.0) {
            return "C";
        } else if (score >= 60.0) {
            return "D";
        } else {
            return "F";
        }
    }

    /**
     * Calcula previamente o diagnóstico de usabilidade em tempo real sem persistência.
     *
     * @param dto Dados das 10 respostas da escala Likert
     * @return DTO contendo o escore calculado e classificações
     */
    public SusEvaluationPreviewDTO calculatePreview(SusEvaluationCreateDTO dto) {
        double score = calculateScore(
                dto.getQ1(), dto.getQ2(), dto.getQ3(), dto.getQ4(), dto.getQ5(),
                dto.getQ6(), dto.getQ7(), dto.getQ8(), dto.getQ9(), dto.getQ10()
        );
        String adjective = calculateAdjectiveRating(score);
        String acceptability = calculateAcceptability(score);
        String grade = calculateGradeLevel(score);
        return new SusEvaluationPreviewDTO(score, adjective, acceptability, grade);
    }

    /**
     * Calcula a média aritmética dos escores SUS arredondada em duas casas decimais.
     *
     * @param evaluations Lista de avaliações SUS
     * @return Média dos escores (0.0 caso a lista esteja vazia)
     */
    public double calculateAverageScore(List<SusEvaluation> evaluations) {
        double average = evaluations.stream()
                .mapToDouble(SusEvaluation::getScore)
                .average()
                .orElse(0.0);
        return roundTwoDecimals(average);
    }

    /**
     * Calcula a taxa percentual de adesão ao questionário SUS limitada a 100%.
     *
     * @param totalEvaluations Quantidade de avaliações respondidas
     * @param enrolledCount    Quantidade de discentes matriculados na turma
     * @return Percentual de adesão arredondado em duas casas decimais
     */
    public double calculateResponseRate(long totalEvaluations, long enrolledCount) {
        if (enrolledCount <= 0) {
            return 0.0;
        }
        double rate = Math.min(100.0, (totalEvaluations * 100.0) / enrolledCount);
        return roundTwoDecimals(rate);
    }

    /**
     * Calcula a distribuição de frequências das classificações adjetivas nas avaliações informadas.
     *
     * @param evaluations Lista de avaliações SUS
     * @return Mapa ordenado de classificação adjetiva para contagem de ocorrências
     */
    public Map<String, Long> calculateDistribution(List<SusEvaluation> evaluations) {
        Map<String, Long> map = initializeAdjectiveMap();
        for (SusEvaluation e : evaluations) {
            String rating = e.getAdjectiveRating();
            map.put(rating, map.getOrDefault(rating, 0L) + 1L);
        }
        return map;
    }

    /**
     * Monta o mapa ordenado de distribuição adjetiva a partir das contagens agregadas do repositório.
     *
     * @param counts Lista de projeções contendo classificação adjetiva e total de ocorrências
     * @return Mapa ordenado de classificação adjetiva para contagem de ocorrências
     */
    public Map<String, Long> calculateDistributionFromCounts(List<SusAdjectiveCountProjection> counts) {
        Map<String, Long> map = initializeAdjectiveMap();
        for (SusAdjectiveCountProjection entry : counts) {
            map.put(entry.getAdjectiveRating(), entry.getCount());
        }
        return map;
    }

    /**
     * Inicializa o mapa ordenado com as quatro faixas adjetivas padrão zeradas.
     *
     * @return Mapa com chaves padrão da Escala SUS zeradas
     */
    public Map<String, Long> initializeAdjectiveMap() {
        Map<String, Long> map = new LinkedHashMap<>();
        map.put("Melhor Imaginável", 0L);
        map.put("Bom", 0L);
        map.put("Regular", 0L);
        map.put("Pobre", 0L);
        return map;
    }

    /**
     * Calcula a média individual (1 a 5) de cada uma das 10 questões da Escala SUS
     * em uma única passada sobre a lista, sem alocações repetidas por avaliação.
     *
     * @param evaluations Lista de avaliações SUS
     * @return Lista com 10 médias arredondadas em duas casas decimais
     */
    public List<Double> calculateQuestionAverages(List<SusEvaluation> evaluations) {
        if (evaluations.isEmpty()) {
            return createZeroAverages();
        }

        long[] sums = new long[10];
        for (SusEvaluation e : evaluations) {
            sums[0] += e.getQ1();
            sums[1] += e.getQ2();
            sums[2] += e.getQ3();
            sums[3] += e.getQ4();
            sums[4] += e.getQ5();
            sums[5] += e.getQ6();
            sums[6] += e.getQ7();
            sums[7] += e.getQ8();
            sums[8] += e.getQ9();
            sums[9] += e.getQ10();
        }

        double count = evaluations.size();
        List<Double> averages = new ArrayList<>(10);
        for (int i = 0; i < 10; i++) {
            averages.add(roundTwoDecimals(sums[i] / count));
        }
        return averages;
    }

    /**
     * Cria uma lista com 10 médias zeradas para cenários sem avaliações registradas.
     *
     * @return Lista mutável de 10 valores {@code 0.0}
     */
    public List<Double> createZeroAverages() {
        List<Double> list = new ArrayList<>(10);
        for (int i = 0; i < 10; i++) {
            list.add(0.0);
        }
        return list;
    }

    /**
     * Arredonda um valor numérico para duas casas decimais.
     *
     * @param value Valor a arredondar
     * @return Valor arredondado em duas casas decimais
     */
    public double roundTwoDecimals(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
