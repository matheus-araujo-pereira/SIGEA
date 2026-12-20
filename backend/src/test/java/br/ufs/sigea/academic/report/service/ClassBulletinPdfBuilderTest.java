package br.ufs.sigea.academic.report.service;

import br.ufs.sigea.academic.activity.domain.Activity;
import br.ufs.sigea.academic.activity.domain.ActivitySubmission;
import br.ufs.sigea.academic.activity.domain.data.ExpectedTriggerData;
import br.ufs.sigea.academic.activity.domain.data.IdentifiedTriggerData;
import br.ufs.sigea.academic.activity.service.DiagnosticConcordanceCalculator;
import br.ufs.sigea.academic.clazz.domain.AcademicClass;
import br.ufs.sigea.academic.dashboard.dto.ClassDashboardDTO;
import br.ufs.sigea.academic.dashboard.dto.GttMetricsDTO;
import br.ufs.sigea.academic.dashboard.dto.PedagogicalMetricsDTO;
import br.ufs.sigea.common.exception.BusinessException;
import br.ufs.sigea.user.domain.User;
import br.ufs.sigea.user.domain.UserRole;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ClassBulletinPdfBuilderTest {

    private ClassBulletinPdfBuilder builder;
    private AcademicClass academicClass;
    private User professor;

    @BeforeEach
    void setUp() {
        builder = new ClassBulletinPdfBuilder(new PdfLayoutHelper(), new DiagnosticConcordanceCalculator());

        professor = User.builder()
                .id(UUID.randomUUID())
                .fullName("Profª. Dra. Ana Waleska")
                .email("anawaleska@academico.ufs.br")
                .role(UserRole.PROFESSOR)
                .build();

        academicClass = AcademicClass.builder()
                .id(UUID.randomUUID())
                .subjectName("Enfermagem Hospitalar")
                .classCode("T01")
                .academicPeriod("2026.1")
                .professor(professor)
                .isClosed(false)
                .build();
    }

    @Test
    @DisplayName("Deve construir Boletim Epidemiológico excluindo defensivamente rascunhos (isDraft = true)")
    void shouldExcludeDraftSubmissionsFromBulletinPdf() throws Exception {
        ActivitySubmission finalSub = ActivitySubmission.builder()
                .id(UUID.randomUUID())
                .isDraft(false)
                .identifiedTriggers(List.of(
                        IdentifiedTriggerData.builder()
                                .triggerCode("M5")
                                .moduleCode("M")
                                .triggerName("Elevação de creatinina sérica")
                                .build()))
                .build();

        ActivitySubmission draftSub = ActivitySubmission.builder()
                .id(UUID.randomUUID())
                .isDraft(true)
                .identifiedTriggers(List.of(
                        IdentifiedTriggerData.builder()
                                .triggerCode("E2")
                                .moduleCode("E")
                                .triggerName("Gatilho Exclusivo de Rascunho")
                                .build()))
                .build();

        ClassDashboardDTO dashboard = ClassDashboardDTO.builder()
                .classId(academicClass.getId())
                .className(academicClass.getFormattedName())
                .professorName(professor.getFullName())
                .academicPeriod("2026.1")
                .isClosed(false)
                .gttMetrics(GttMetricsDTO.builder()
                        .totalAdmissions(1)
                        .totalPatientDays(5)
                        .totalAdverseEvents(1)
                        .admissionsWithAdverseEvents(1)
                        .adverseEventsPer1000PatientDays(200.0)
                        .adverseEventsPer100Admissions(100.0)
                        .percentAdmissionsWithAdverseEvents(100.0)
                        .harmDistribution(Map.of("F", 1L))
                        .build())
                .pedagogicalMetrics(PedagogicalMetricsDTO.builder()
                        .totalEnrolledStudents(10)
                        .totalActivities(2)
                        .totalSubmissions(1)
                        .build())
                .build();

        byte[] pdf = builder.build(academicClass, dashboard, List.of(finalSub, draftSub));
        assertThat(new String(pdf, 0, 4, StandardCharsets.US_ASCII)).isEqualTo("%PDF");

        String text = extractAllText(pdf);
        assertThat(text).contains("M5");
        assertThat(text).contains("Elevação de creatinina sérica");
        assertThat(text).doesNotContain("Gatilho Exclusivo de Rascunho");
        assertThat(text).doesNotContain("6. CONCORDÂNCIA DIAGNÓSTICA FRENTE AO PADRÃO-OURO (IHI-GTT)");
    }

    @Test
    @DisplayName("Deve incluir seção 6 de concordância diagnóstica quando ao menos uma atividade possuir gabarito")
    void shouldIncludeConcordanceSectionWhenGoldStandardExists() throws Exception {
        Activity activityWithGoldStandard = Activity.builder()
                .id(UUID.randomUUID())
                .title("Caso Com Gabarito")
                .academicClass(academicClass)
                .expectedTriggers(List.of(
                        ExpectedTriggerData.builder()
                                .triggerCode("M5")
                                .expectedSeverityCode("F")
                                .build(),
                        ExpectedTriggerData.builder()
                                .triggerCode("C7")
                                .expectedSeverityCode("E")
                                .build()))
                .build();

        Activity activityWithoutGoldStandard = Activity.builder()
                .id(UUID.randomUUID())
                .title("Caso Sem Gabarito")
                .academicClass(academicClass)
                .expectedTriggers(null)
                .build();

        // Submissão 1: 2 VP, 0 FP, 0 FN, Prec 100%, Rec 100%, F1 100%, NCC MERP 100%
        ActivitySubmission perfectSub = ActivitySubmission.builder()
                .id(UUID.randomUUID())
                .activity(activityWithGoldStandard)
                .isDraft(false)
                .identifiedTriggers(List.of(
                        IdentifiedTriggerData.builder()
                                .triggerCode("M5").moduleCode("M").triggerName("Creatinina").harmSeverityLetter("F").build(),
                        IdentifiedTriggerData.builder()
                                .triggerCode("C7").moduleCode("C").triggerName("Queda").harmSeverityLetter("E").build()))
                .build();

        // Submissão 2: 1 VP (M5 com gravidade divergente E != F), 1 FP (S1), 1 FN (C7) -> Prec 50%, Rec 50%, F1 50%, NCC 0%
        ActivitySubmission partialSub = ActivitySubmission.builder()
                .id(UUID.randomUUID())
                .activity(activityWithGoldStandard)
                .isDraft(false)
                .identifiedTriggers(List.of(
                        IdentifiedTriggerData.builder()
                                .triggerCode("M5").moduleCode("M").triggerName("Creatinina").harmSeverityLetter("E").build(),
                        IdentifiedTriggerData.builder()
                                .triggerCode("S1").moduleCode("S").triggerName("Reoperação").harmSeverityLetter("F").build()))
                .build();

        // Submissão 3: atividade sem gabarito (não entra na contagem de auditorias avaliadas)
        ActivitySubmission noGoldSub = ActivitySubmission.builder()
                .id(UUID.randomUUID())
                .activity(activityWithoutGoldStandard)
                .isDraft(false)
                .identifiedTriggers(List.of(
                        IdentifiedTriggerData.builder()
                                .triggerCode("C1").moduleCode("C").triggerName("Transfusão").harmSeverityLetter("E").build()))
                .build();

        // Submissão 4: rascunho em atividade com gabarito (deve ser ignorado)
        ActivitySubmission draftSub = ActivitySubmission.builder()
                .id(UUID.randomUUID())
                .activity(activityWithGoldStandard)
                .isDraft(true)
                .identifiedTriggers(List.of())
                .build();

        ClassDashboardDTO dashboard = ClassDashboardDTO.builder()
                .gttMetrics(GttMetricsDTO.builder()
                        .totalAdmissions(3)
                        .totalPatientDays(15)
                        .totalAdverseEvents(3)
                        .admissionsWithAdverseEvents(3)
                        .adverseEventsPer1000PatientDays(200.0)
                        .adverseEventsPer100Admissions(100.0)
                        .percentAdmissionsWithAdverseEvents(100.0)
                        .harmDistribution(Map.of("E", 1L, "F", 2L))
                        .build())
                .pedagogicalMetrics(PedagogicalMetricsDTO.builder()
                        .totalEnrolledStudents(10)
                        .totalActivities(2)
                        .totalSubmissions(3)
                        .build())
                .build();

        byte[] pdf = builder.build(academicClass, dashboard, List.of(perfectSub, partialSub, noGoldSub, draftSub));
        String text = extractAllText(pdf);

        assertThat(text)
                .contains("6. CONCORDÂNCIA DIAGNÓSTICA FRENTE AO PADRÃO-OURO (IHI-GTT)")
                .contains("Precisão Média")
                .contains("Sensibilidade Média")
                .contains("F1-Score Médio")
                .contains("Concordância NCC MERP")
                .contains("75,00%")
                .contains("50,00%")
                .contains("Auditorias Avaliadas")
                .contains("Verdadeiros Positivos (VP)")
                .contains("Falsos Positivos (FP)")
                .contains("Falsos Negativos (FN)");
    }

    @Test
    @DisplayName("Deve construir boletim para turma encerrada, sem gatilhos e com campos nulos")
    void shouldBuildBulletinWithClosedClassAndNullFields() throws Exception {
        academicClass.setIsClosed(true);

        ActivitySubmission nullTriggersSub = ActivitySubmission.builder()
                .id(UUID.randomUUID())
                .isDraft(false)
                .identifiedTriggers(null)
                .build();

        ActivitySubmission sparseTriggerSub = ActivitySubmission.builder()
                .id(UUID.randomUUID())
                .isDraft(false)
                .identifiedTriggers(List.of(
                        IdentifiedTriggerData.builder().triggerCode(null).moduleCode(null).triggerName(null).build(),
                        IdentifiedTriggerData.builder().triggerCode("S1").moduleCode(null).triggerName(null).build()))
                .build();

        ClassDashboardDTO dashboard = ClassDashboardDTO.builder()
                .gttMetrics(GttMetricsDTO.builder()
                        .totalAdmissions(0)
                        .totalPatientDays(0)
                        .totalAdverseEvents(0)
                        .admissionsWithAdverseEvents(0)
                        .adverseEventsPer1000PatientDays(0.0)
                        .adverseEventsPer100Admissions(0.0)
                        .percentAdmissionsWithAdverseEvents(0.0)
                        .harmDistribution(Map.of())
                        .build())
                .pedagogicalMetrics(PedagogicalMetricsDTO.builder()
                        .totalEnrolledStudents(null)
                        .totalActivities(null)
                        .totalSubmissions(null)
                        .build())
                .build();

        byte[] pdfWithSparse = builder.build(academicClass, dashboard, List.of(nullTriggersSub, sparseTriggerSub));
        assertThat(extractAllText(pdfWithSparse)).contains("Encerrada").contains("S1");

        byte[] pdfEmpty = builder.build(academicClass, dashboard, List.of());
        assertThat(extractAllText(pdfEmpty)).contains("Nenhum gatilho clínico registrado na base de dados da turma.");
    }

    @Test
    @DisplayName("Deve lançar BusinessException em caso de falha interna ao gerar boletim PDF")
    void shouldThrowBusinessExceptionOnInternalError() {
        AcademicClass brokenClass = mock(AcademicClass.class);
        when(brokenClass.getFormattedName()).thenThrow(new RuntimeException("Erro simulado"));

        ClassDashboardDTO dashboard = ClassDashboardDTO.builder()
                .gttMetrics(GttMetricsDTO.builder()
                        .totalAdmissions(1)
                        .totalPatientDays(1)
                        .totalAdverseEvents(0)
                        .harmDistribution(Map.of())
                        .build())
                .pedagogicalMetrics(PedagogicalMetricsDTO.builder().build())
                .build();

        assertThatThrownBy(() -> builder.build(brokenClass, dashboard, List.of()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Falha ao gerar boletim epidemiológico em PDF");
    }

    private String extractAllText(byte[] pdf) throws Exception {
        StringBuilder sb = new StringBuilder();
        try (PdfReader reader = new PdfReader(pdf)) {
            PdfTextExtractor extractor = new PdfTextExtractor(reader);
            for (int page = 1; page <= reader.getNumberOfPages(); page++) {
                sb.append(extractor.getTextFromPage(page)).append('\n');
            }
        }
        return sb.toString();
    }
}
