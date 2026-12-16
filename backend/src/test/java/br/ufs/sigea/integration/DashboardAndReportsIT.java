package br.ufs.sigea.integration;

import br.ufs.sigea.academic.activity.domain.Activity;
import br.ufs.sigea.academic.activity.domain.ActivitySubmission;
import br.ufs.sigea.academic.activity.domain.data.IdentifiedTriggerData;
import br.ufs.sigea.academic.activity.domain.data.QualityToolsData;
import br.ufs.sigea.academic.clazz.domain.AcademicClass;
import br.ufs.sigea.academic.dashboard.dto.ClassDashboardDTO;
import br.ufs.sigea.academic.dashboard.service.ClassDashboardService;
import br.ufs.sigea.user.domain.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Testes de integração reais contra PostgreSQL 16 validando a exclusão de rascunhos
 * ({@code isDraft = true}) no {@link ClassDashboardService} e nos relatórios da turma (PDF/CSV),
 * bem como a presença de todas as 6 Ferramentas da Qualidade no relatório PDF individual.
 */
class DashboardAndReportsIT extends AbstractPostgresIntegrationTest {

    @Autowired
    private ClassDashboardService classDashboardService;

    private User professor;
    private User studentFinal;
    private User studentDraft;
    private AcademicClass academicClass;
    private Activity activity;
    private ActivitySubmission finalSubmission;
    private ActivitySubmission draftSubmission;

    @BeforeEach
    void setUpScenario() {
        professor = persistProfessor("prof.report");
        studentFinal = persistStudent("aluno.definitivo");
        studentDraft = persistStudent("aluno.rascunho");
        academicClass = persistClass(professor, Set.of(studentFinal, studentDraft));

        activity = persistActivity(
                academicClass,
                "Auditoria Clínica GTT Integrada " + shortId(),
                buildSampleClinicalCase("Paciente Fictício Relatório", 10)
        );

        finalSubmission = submissionRepository.saveAndFlush(ActivitySubmission.builder()
                .activity(activity)
                .student(studentFinal)
                .identifiedTriggers(List.of(
                        IdentifiedTriggerData.builder()
                                .triggerCode("M5")
                                .moduleCode("M")
                                .triggerName("Elevação de ureia ou creatinina sérica para valor duas vezes superior ao basal")
                                .isHarm(true)
                                .harmSeverityLetter("F")
                                .clinicalJustification("Lesão renal aguda associada a antimicrobiano nefrotóxico.")
                                .build()
                ))
                .qualityToolsData(buildCompleteSixQualityTools())
                .isDraft(false)
                .grade(new BigDecimal("9.00"))
                .professorFeedback("Excelente análise epidemiológica com todas as 6 ferramentas da qualidade.")
                .gradedAt(Instant.now())
                .build());

        draftSubmission = submissionRepository.saveAndFlush(ActivitySubmission.builder()
                .activity(activity)
                .student(studentDraft)
                .identifiedTriggers(List.of(
                        IdentifiedTriggerData.builder()
                                .triggerCode("S6")
                                .moduleCode("S")
                                .triggerName("Morte intra ou no pós-operatório")
                                .isHarm(true)
                                .harmSeverityLetter("I")
                                .clinicalJustification("Rascunho em andamento - não deve compor estatísticas.")
                                .build(),
                        IdentifiedTriggerData.builder()
                                .triggerCode("E1")
                                .moduleCode("E")
                                .triggerName("Readmissão no serviço de urgência em 48 horas")
                                .isHarm(true)
                                .harmSeverityLetter("H")
                                .clinicalJustification("Rascunho secundário.")
                                .build()
                ))
                .qualityToolsData(QualityToolsData.builder()
                        .brainstormingNotes(List.of("Ideia provisória em rascunho"))
                        .build())
                .isDraft(true)
                .build());
    }

    @AfterEach
    void tearDownScenario() {
        submissionRepository.deleteById(finalSubmission.getId());
        submissionRepository.deleteById(draftSubmission.getId());
        activityRepository.deleteById(activity.getId());
        academicClassRepository.deleteById(academicClass.getId());
        userRepository.deleteById(studentFinal.getId());
        userRepository.deleteById(studentDraft.getId());
        userRepository.deleteById(professor.getId());
    }

    @Test
    @DisplayName("Deve excluir submissões em rascunho (isDraft = true) no ClassDashboardService consultando PostgreSQL real")
    void shouldExcludeDraftsInClassDashboardService() {
        ClassDashboardDTO dashboard = classDashboardService.getClassDashboard(academicClass.getId(), professor);

        assertThat(dashboard.getGttMetrics().getTotalAdmissions()).isEqualTo(1);
        assertThat(dashboard.getGttMetrics().getTotalPatientDays()).isEqualTo(10);
        assertThat(dashboard.getGttMetrics().getTotalAdverseEvents()).isEqualTo(1);
        assertThat(dashboard.getGttMetrics().getAdmissionsWithAdverseEvents()).isEqualTo(1);
        assertThat(dashboard.getGttMetrics().getAdverseEventsPer1000PatientDays()).isEqualTo(100.0);
        assertThat(dashboard.getGttMetrics().getAdverseEventsPer100Admissions()).isEqualTo(100.0);
        assertThat(dashboard.getGttMetrics().getPercentAdmissionsWithAdverseEvents()).isEqualTo(100.0);
        assertThat(dashboard.getGttMetrics().getHarmDistribution())
                .containsEntry("F", 1L)
                .containsEntry("H", 0L)
                .containsEntry("I", 0L);

        assertThat(dashboard.getPedagogicalMetrics().getTotalEnrolledStudents()).isEqualTo(2);
        assertThat(dashboard.getPedagogicalMetrics().getTotalActivities()).isEqualTo(1);
        assertThat(dashboard.getPedagogicalMetrics().getTotalSubmissions()).isEqualTo(1);
        assertThat(dashboard.getPedagogicalMetrics().getGradedSubmissions()).isEqualTo(1);
        assertThat(dashboard.getPedagogicalMetrics().getPendingGradingSubmissions()).isEqualTo(0);
        assertThat(dashboard.getPedagogicalMetrics().getClassAverageGrade()).isEqualTo(9.0);
        assertThat(dashboard.getPedagogicalMetrics().getTopIdentifiedTriggers())
                .extracting("triggerCode")
                .containsExactly("M5");
    }

    @Test
    @DisplayName("Deve excluir submissões em rascunho na exportação do boletim PDF e dataset CSV da turma")
    void shouldExcludeDraftsInClassBulletinPdfAndResearchCsv() throws Exception {
        // 1. Boletim Epidemiológico em PDF da turma
        ResponseEntity<byte[]> pdfResponse = restTemplate.exchange(
                "/api/academic/classes/" + academicClass.getId() + "/export/pdf",
                HttpMethod.GET,
                new HttpEntity<>(bearerHeaders(professor)),
                byte[].class
        );

        assertThat(pdfResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(pdfResponse.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PDF);
        byte[] pdfBytes = pdfResponse.getBody();
        assertThat(pdfBytes).isNotNull().isNotEmpty();
        assertThat(new String(pdfBytes, 0, 4, StandardCharsets.US_ASCII)).isEqualTo("%PDF");

        String bulletinText = extractPdfText(pdfBytes);
        assertThat(bulletinText)
                .contains("M5")
                .contains("Total Dias-Paciente: 10")
                .contains("Total de EA com Dano: 1")
                .contains("Prontuários c/ Dano: 1 de 1")
                .doesNotContain("S6")
                .doesNotContain("E1")
                .doesNotContain("Total Dias-Paciente: 20");

        // 2. Dataset de Pesquisa em CSV da turma
        ResponseEntity<byte[]> csvResponse = restTemplate.exchange(
                "/api/academic/classes/" + academicClass.getId() + "/export/csv",
                HttpMethod.GET,
                new HttpEntity<>(bearerHeaders(professor)),
                byte[].class
        );

        assertThat(csvResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        byte[] csvBytes = csvResponse.getBody();
        assertThat(csvBytes).isNotNull().isNotEmpty();

        String csvContent = new String(csvBytes, StandardCharsets.UTF_8);
        List<String> nonEmptyLines = csvContent.lines()
                .filter(line -> !line.isBlank())
                .toList();

        assertThat(nonEmptyLines).hasSize(2); // 1 cabeçalho + 1 submissão definitiva (rascunho excluído)
        assertThat(csvContent)
                .contains(finalSubmission.getId().toString())
                .contains(studentFinal.getEmail())
                .contains("M5")
                .doesNotContain(draftSubmission.getId().toString())
                .doesNotContain(studentDraft.getEmail())
                .doesNotContain("S6")
                .doesNotContain("E1");
    }

    @Test
    @DisplayName("Deve incluir todas as 6 Ferramentas da Qualidade no PDF individual a partir do JSONB persistido no PostgreSQL")
    void shouldIncludeAllSixQualityToolsInIndividualSubmissionPdf() throws Exception {
        ResponseEntity<byte[]> pdfResponse = restTemplate.exchange(
                "/api/academic/submissions/" + finalSubmission.getId() + "/export/pdf",
                HttpMethod.GET,
                new HttpEntity<>(bearerHeaders(professor)),
                byte[].class
        );

        assertThat(pdfResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(pdfResponse.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PDF);
        byte[] pdfBytes = pdfResponse.getBody();
        assertThat(pdfBytes).isNotNull().isNotEmpty();
        assertThat(new String(pdfBytes, 0, 4, StandardCharsets.US_ASCII)).isEqualTo("%PDF");

        String pdfText = extractPdfText(pdfBytes).replaceAll("\\s+", " ");

        // 1. Ishikawa 6M
        assertThat(pdfText)
                .contains("A. Diagrama de Causa e Efeito (Ishikawa 6M):")
                .contains("Nefrotoxicidade por ausência de monitoramento sérico")
                .contains("Ausência de protocolo de vancocinemia de vale");

        // 2. Matriz GUT
        assertThat(pdfText)
                .contains("B. Matriz de Priorização GUT")
                .contains("Monitorização tardia da função renal")
                .contains("80");

        // 3. Plano de Ação 5W2H
        assertThat(pdfText)
                .contains("C. Plano de Ação 5W2H:")
                .contains("Implantar protocolo de vancocinemia em 48h")
                .contains("Farmácia Clínica e Enfermagem");

        // 4. Ciclo PDCA / PDSA
        assertThat(pdfText)
                .contains("D. Ciclo de Melhoria Contínua (PDCA / PDSA):")
                .contains("Estabelecer meta de 100% de dosagem sérica no terceiro dia")
                .contains("Padronizar gatilho automático de alerta laboratorial");

        // 5. Matriz SWOT (FOFA)
        assertThat(pdfText)
                .contains("E. Matriz SWOT (FOFA")
                .contains("Núcleo de Segurança do Paciente atuante")
                .contains("Alta rotatividade de profissionais em plantões");

        // 6. Brainstorming
        assertThat(pdfText)
                .contains("F. Brainstorming (Chuva de Ideias):")
                .contains("Checklist beira-leito para drogas nefrotóxicas")
                .contains("Notificação automática de creatinina maior que 2x o basal");

        // Gatilho e parecer docente
        assertThat(pdfText)
                .contains("M5")
                .contains("Excelente análise epidemiológica com todas as 6 ferramentas da qualidade.");
    }
}
