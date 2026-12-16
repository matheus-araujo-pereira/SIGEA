package br.ufs.sigea.academic.sus.service;

import br.ufs.sigea.academic.clazz.domain.AcademicClass;
import br.ufs.sigea.academic.clazz.repository.AcademicClassRepository;
import br.ufs.sigea.academic.sus.domain.SusEvaluation;
import br.ufs.sigea.academic.sus.dto.SusClassSummaryDTO;
import br.ufs.sigea.academic.sus.dto.SusEvaluationCreateDTO;
import br.ufs.sigea.academic.sus.dto.SusEvaluationPreviewDTO;
import br.ufs.sigea.academic.sus.dto.SusEvaluationResponseDTO;
import br.ufs.sigea.academic.sus.dto.SusGeneralSummaryDTO;
import br.ufs.sigea.academic.sus.repository.SusEvaluationRepository;
import br.ufs.sigea.academic.sus.repository.SusGeneralMetricsProjection;
import br.ufs.sigea.common.exception.BusinessException;
import br.ufs.sigea.common.exception.ResourceNotFoundException;
import br.ufs.sigea.common.util.CsvExportUtil;
import br.ufs.sigea.user.domain.User;
import br.ufs.sigea.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Serviço responsável pela gestão de avaliações da Escala SUS (System Usability Scale),
 * orquestração de sumários psicométricos e extração de dados para pesquisa acadêmica.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SusEvaluationService {

    private final SusEvaluationRepository susEvaluationRepository;
    private final UserRepository userRepository;
    private final AcademicClassRepository academicClassRepository;
    private final SusStatisticsCalculator statisticsCalculator;

    /**
     * Submete uma nova avaliação da Escala SUS para o estudante autenticado.
     *
     * @param dto       Dados das 10 respostas da escala Likert e comentários
     * @param studentId Identificador único do estudante
     * @return DTO com o escore calculado e classificações
     */
    @Transactional
    public SusEvaluationResponseDTO createEvaluation(SusEvaluationCreateDTO dto, UUID studentId) {
        log.info("Processando avaliação SUS para o estudante ID: {}", studentId);

        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Estudante não encontrado com ID: " + studentId));

        AcademicClass academicClass = null;
        if (dto.getAcademicClassId() != null) {
            academicClass = academicClassRepository.findById(dto.getAcademicClassId())
                    .orElseThrow(() -> new ResourceNotFoundException("Turma não encontrada com ID: " + dto.getAcademicClassId()));

            if (susEvaluationRepository.existsByStudentIdAndAcademicClassId(studentId, dto.getAcademicClassId())) {
                throw new BusinessException("Você já enviou a avaliação de usabilidade desta turma.");
            }
        } else {
            if (susEvaluationRepository.existsByStudentIdAndAcademicClassIsNull(studentId)) {
                throw new BusinessException("Você já enviou a avaliação geral de usabilidade do sistema.");
            }
        }

        double score = statisticsCalculator.calculateScore(
                dto.getQ1(), dto.getQ2(), dto.getQ3(), dto.getQ4(), dto.getQ5(),
                dto.getQ6(), dto.getQ7(), dto.getQ8(), dto.getQ9(), dto.getQ10()
        );

        String adjective = statisticsCalculator.calculateAdjectiveRating(score);
        String acceptability = statisticsCalculator.calculateAcceptability(score);
        String gradeLevel = statisticsCalculator.calculateGradeLevel(score);

        SusEvaluation evaluation = SusEvaluation.builder()
                .student(student)
                .academicClass(academicClass)
                .q1(dto.getQ1())
                .q2(dto.getQ2())
                .q3(dto.getQ3())
                .q4(dto.getQ4())
                .q5(dto.getQ5())
                .q6(dto.getQ6())
                .q7(dto.getQ7())
                .q8(dto.getQ8())
                .q9(dto.getQ9())
                .q10(dto.getQ10())
                .score(score)
                .adjectiveRating(adjective)
                .acceptability(acceptability)
                .gradeLevel(gradeLevel)
                .suggestions(dto.getSuggestions())
                .build();

        SusEvaluation saved = susEvaluationRepository.save(evaluation);
        log.info("Avaliação SUS registrada com sucesso. ID: {}, Escore: {}", saved.getId(), score);

        return toResponseDTO(saved);
    }

    /**
     * Recupera a avaliação SUS do estudante para uma turma ou para o sistema geral.
     *
     * @param studentId       Identificador do estudante
     * @param academicClassId Identificador da turma (opcional)
     * @return Optional contendo a avaliação, caso já realizada
     */
    @Transactional(readOnly = true)
    public Optional<SusEvaluationResponseDTO> getMyEvaluation(UUID studentId, UUID academicClassId) {
        if (academicClassId != null) {
            return susEvaluationRepository.findByStudentIdAndAcademicClassId(studentId, academicClassId)
                    .map(this::toResponseDTO);
        }
        return susEvaluationRepository.findByStudentIdAndAcademicClassIsNull(studentId)
                .map(this::toResponseDTO);
    }

    /**
     * Lista todas as avaliações SUS submetidas pelo estudante.
     *
     * @param studentId Identificador do estudante
     * @return Lista de avaliações do estudante
     */
    @Transactional(readOnly = true)
    public List<SusEvaluationResponseDTO> getMyEvaluations(UUID studentId) {
        return susEvaluationRepository.findByStudentIdWithDetails(studentId).stream()
                .map(this::toResponseDTO)
                .toList();
    }

    /**
     * Calcula o sumário psicométrico consolidado da Escala SUS para uma turma específica.
     *
     * @param classId Identificador da turma acadêmica
     * @return DTO com média, taxa de adesão, distribuição e médias por pergunta
     */
    @Transactional(readOnly = true)
    public SusClassSummaryDTO getClassSummary(UUID classId) {
        AcademicClass academicClass = academicClassRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Turma não encontrada com ID: " + classId));

        List<SusEvaluation> evaluations = susEvaluationRepository.findByAcademicClassIdWithDetails(classId);
        long totalEvaluations = evaluations.size();
        long enrolledCount = academicClassRepository.countStudentsByClassId(classId);
        double responseRate = statisticsCalculator.calculateResponseRate(totalEvaluations, enrolledCount);

        if (evaluations.isEmpty()) {
            return SusClassSummaryDTO.builder()
                    .classId(classId)
                    .className(academicClass.getFormattedName())
                    .totalEvaluations(0)
                    .enrolledStudentsCount(enrolledCount)
                    .responseRatePercentage(responseRate)
                    .averageScore(0.0)
                    .adjectiveRating("Sem Respostas")
                    .acceptability("Sem Respostas")
                    .gradeLevel("N/A")
                    .adjectiveDistribution(statisticsCalculator.initializeAdjectiveMap())
                    .questionAverages(statisticsCalculator.createZeroAverages())
                    .evaluations(List.of())
                    .build();
        }

        double averageScore = statisticsCalculator.calculateAverageScore(evaluations);
        String adjective = statisticsCalculator.calculateAdjectiveRating(averageScore);
        String acceptability = statisticsCalculator.calculateAcceptability(averageScore);
        String gradeLevel = statisticsCalculator.calculateGradeLevel(averageScore);
        Map<String, Long> distribution = statisticsCalculator.calculateDistribution(evaluations);
        List<Double> questionAverages = statisticsCalculator.calculateQuestionAverages(evaluations);

        List<SusEvaluationResponseDTO> responseList = evaluations.stream()
                .map(this::toResponseDTO)
                .toList();

        return SusClassSummaryDTO.builder()
                .classId(classId)
                .className(academicClass.getFormattedName())
                .totalEvaluations(totalEvaluations)
                .enrolledStudentsCount(enrolledCount)
                .responseRatePercentage(responseRate)
                .averageScore(averageScore)
                .adjectiveRating(adjective)
                .acceptability(acceptability)
                .gradeLevel(gradeLevel)
                .adjectiveDistribution(distribution)
                .questionAverages(questionAverages)
                .evaluations(responseList)
                .build();
    }

    /**
     * Calcula o sumário psicométrico consolidado global de todo o sistema para a administração.
     *
     * @return DTO com média global, distribuição e médias de questões
     */
    @Transactional(readOnly = true)
    public SusGeneralSummaryDTO getGeneralSummary() {
        SusGeneralMetricsProjection metrics = susEvaluationRepository.findGeneralAggregateMetrics();
        if (metrics == null || metrics.getTotalEvaluations() == 0) {
            return SusGeneralSummaryDTO.builder()
                    .totalEvaluations(0)
                    .averageScore(0.0)
                    .adjectiveRating("Sem Respostas")
                    .acceptability("Sem Respostas")
                    .gradeLevel("N/A")
                    .adjectiveDistribution(statisticsCalculator.initializeAdjectiveMap())
                    .questionAverages(statisticsCalculator.createZeroAverages())
                    .build();
        }

        double averageScore = statisticsCalculator.roundTwoDecimals(metrics.getAverageScore());
        String adjective = statisticsCalculator.calculateAdjectiveRating(averageScore);
        String acceptability = statisticsCalculator.calculateAcceptability(averageScore);
        String gradeLevel = statisticsCalculator.calculateGradeLevel(averageScore);
        Map<String, Long> distribution = statisticsCalculator.calculateDistributionFromCounts(
                susEvaluationRepository.countByAdjectiveRating());
        List<Double> questionAverages = List.of(
                statisticsCalculator.roundTwoDecimals(metrics.getAvgQ1()),
                statisticsCalculator.roundTwoDecimals(metrics.getAvgQ2()),
                statisticsCalculator.roundTwoDecimals(metrics.getAvgQ3()),
                statisticsCalculator.roundTwoDecimals(metrics.getAvgQ4()),
                statisticsCalculator.roundTwoDecimals(metrics.getAvgQ5()),
                statisticsCalculator.roundTwoDecimals(metrics.getAvgQ6()),
                statisticsCalculator.roundTwoDecimals(metrics.getAvgQ7()),
                statisticsCalculator.roundTwoDecimals(metrics.getAvgQ8()),
                statisticsCalculator.roundTwoDecimals(metrics.getAvgQ9()),
                statisticsCalculator.roundTwoDecimals(metrics.getAvgQ10())
        );

        return SusGeneralSummaryDTO.builder()
                .totalEvaluations(metrics.getTotalEvaluations())
                .averageScore(averageScore)
                .adjectiveRating(adjective)
                .acceptability(acceptability)
                .gradeLevel(gradeLevel)
                .adjectiveDistribution(distribution)
                .questionAverages(questionAverages)
                .build();
    }

    /**
     * Exporta os dados brutos psicométricos do questionário SUS de uma turma em formato CSV (RFC 4180).
     *
     * @param classId Identificador da turma
     * @return Array de bytes com codificação UTF-8 e Byte Order Mark (\uFEFF)
     */
    @Transactional(readOnly = true)
    public byte[] exportClassSusCsv(UUID classId) {
        AcademicClass academicClass = academicClassRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Turma não encontrada com ID: " + classId));

        List<SusEvaluation> evaluations = susEvaluationRepository.findByAcademicClassIdWithDetails(classId);
        return buildCsvBytes(evaluations, academicClass.getFormattedName());
    }

    /**
     * Exporta os dados brutos psicométricos de todas as avaliações SUS do sistema em formato CSV.
     *
     * @return Array de bytes com codificação UTF-8 e Byte Order Mark (\uFEFF)
     */
    @Transactional(readOnly = true)
    public byte[] exportGlobalSusCsv() {
        List<SusEvaluation> evaluations = susEvaluationRepository.findAllWithDetails();
        return buildCsvBytes(evaluations, "Geral_SIGEA");
    }

    /**
     * Calcula previamente o diagnóstico de usabilidade em tempo real sem persistência.
     *
     * @param dto Dados das 10 respostas da escala Likert
     * @return DTO contendo o escore calculado e classificações
     */
    public SusEvaluationPreviewDTO calculatePreview(SusEvaluationCreateDTO dto) {
        return statisticsCalculator.calculatePreview(dto);
    }

    private byte[] buildCsvBytes(List<SusEvaluation> evaluations, String contextName) {
        DateTimeFormatter dtf = DateTimeFormatter.ISO_INSTANT;
        CsvExportUtil csv = CsvExportUtil.create().header(
                "id", "data_envio", "turma", "estudante_anonimizado", "matricula",
                "q1", "q2", "q3", "q4", "q5", "q6", "q7", "q8", "q9", "q10",
                "escore_sus", "classificacao_adjetiva", "aceitabilidade", "conceito_escolar", "sugestoes"
        );

        for (SusEvaluation e : evaluations) {
            String className = e.getAcademicClass() != null ? e.getAcademicClass().getFormattedName() : contextName;
            String studentAnon = "DISCENTE-" + e.getStudent().getId().toString().substring(0, 8);
            String reg = e.getStudent().getRegistrationNumber() != null ? e.getStudent().getRegistrationNumber() : "";

            csv.addRow(
                    e.getId().toString(),
                    dtf.format(e.getCreatedAt()),
                    className,
                    studentAnon,
                    reg,
                    e.getQ1(), e.getQ2(), e.getQ3(), e.getQ4(), e.getQ5(),
                    e.getQ6(), e.getQ7(), e.getQ8(), e.getQ9(), e.getQ10(),
                    e.getScore(),
                    e.getAdjectiveRating(),
                    e.getAcceptability(),
                    e.getGradeLevel(),
                    e.getSuggestions() != null ? e.getSuggestions() : ""
            );
        }

        return csv.toByteArray();
    }

    private SusEvaluationResponseDTO toResponseDTO(SusEvaluation e) {
        return SusEvaluationResponseDTO.builder()
                .id(e.getId())
                .studentId(e.getStudent().getId())
                .studentName(e.getStudent().getFullName())
                .studentEmail(e.getStudent().getEmail())
                .studentRegistration(e.getStudent().getRegistrationNumber())
                .academicClassId(e.getAcademicClass() != null ? e.getAcademicClass().getId() : null)
                .className(e.getAcademicClass() != null ? e.getAcademicClass().getFormattedName() : null)
                .q1(e.getQ1())
                .q2(e.getQ2())
                .q3(e.getQ3())
                .q4(e.getQ4())
                .q5(e.getQ5())
                .q6(e.getQ6())
                .q7(e.getQ7())
                .q8(e.getQ8())
                .q9(e.getQ9())
                .q10(e.getQ10())
                .score(e.getScore())
                .adjectiveRating(e.getAdjectiveRating())
                .acceptability(e.getAcceptability())
                .gradeLevel(e.getGradeLevel())
                .suggestions(e.getSuggestions())
                .createdAt(e.getCreatedAt())
                .build();
    }
}
