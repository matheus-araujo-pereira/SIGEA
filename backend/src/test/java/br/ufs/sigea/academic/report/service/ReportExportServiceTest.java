package br.ufs.sigea.academic.report.service;

import br.ufs.sigea.academic.activity.domain.Activity;
import br.ufs.sigea.academic.activity.domain.ActivitySubmission;
import br.ufs.sigea.academic.activity.domain.data.ClinicalCaseData;
import br.ufs.sigea.academic.activity.domain.data.ExpectedTriggerData;
import br.ufs.sigea.academic.activity.domain.data.FiveWTwoHItemData;
import br.ufs.sigea.academic.activity.domain.data.GutItemData;
import br.ufs.sigea.academic.activity.domain.data.IdentifiedTriggerData;
import br.ufs.sigea.academic.activity.domain.data.IshikawaData;
import br.ufs.sigea.academic.activity.domain.data.PdcaData;
import br.ufs.sigea.academic.activity.domain.data.QualityToolsData;
import br.ufs.sigea.academic.activity.domain.data.SwotData;
import br.ufs.sigea.academic.activity.repository.ActivitySubmissionRepository;
import br.ufs.sigea.academic.activity.service.DiagnosticConcordanceCalculator;
import br.ufs.sigea.academic.clazz.domain.AcademicClass;
import br.ufs.sigea.academic.clazz.repository.AcademicClassRepository;
import br.ufs.sigea.academic.dashboard.dto.ClassDashboardDTO;
import br.ufs.sigea.academic.dashboard.dto.GttMetricsDTO;
import br.ufs.sigea.academic.dashboard.dto.PedagogicalMetricsDTO;
import br.ufs.sigea.academic.dashboard.service.ClassDashboardService;
import br.ufs.sigea.common.exception.BusinessException;
import br.ufs.sigea.common.exception.ResourceNotFoundException;
import br.ufs.sigea.user.domain.User;
import br.ufs.sigea.user.domain.UserRole;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportExportServiceTest {

    @Mock
    private ActivitySubmissionRepository submissionRepository;

    @Mock
    private AcademicClassRepository classRepository;

    @Mock
    private ClassDashboardService classDashboardService;

    private ReportExportService reportExportService;

    private User adminUser;
    private User professorUser;
    private User otherProfessorUser;
    private User studentUser;
    private User otherStudentUser;

    private AcademicClass academicClass;
    private Activity activity;
    private ActivitySubmission submission;

    @BeforeEach
    void setUp() {
        PdfLayoutHelper pdfLayoutHelper = new PdfLayoutHelper();
        DiagnosticConcordanceCalculator concordanceCalculator = new DiagnosticConcordanceCalculator();
        SubmissionPdfBuilder submissionPdfBuilder = new SubmissionPdfBuilder(pdfLayoutHelper);
        ClassBulletinPdfBuilder classBulletinPdfBuilder = new ClassBulletinPdfBuilder(pdfLayoutHelper, concordanceCalculator);
        ReportCsvExporter reportCsvExporter = new ReportCsvExporter(concordanceCalculator);

        reportExportService = new ReportExportService(
                submissionRepository,
                classRepository,
                classDashboardService,
                submissionPdfBuilder,
                classBulletinPdfBuilder,
                reportCsvExporter
        );

        adminUser = User.builder()
                .id(UUID.randomUUID())
                .fullName("Administrador SIGEA")
                .email("admin@academico.ufs.br")
                .role(UserRole.ADMIN)
                .build();

        professorUser = User.builder()
                .id(UUID.randomUUID())
                .fullName("Profª. Dra. Ana Waleska")
                .email("anawaleska@academico.ufs.br")
                .role(UserRole.PROFESSOR)
                .build();

        otherProfessorUser = User.builder()
                .id(UUID.randomUUID())
                .fullName("Prof. Dr. Gilton Ferreira")
                .email("gilton@academico.ufs.br")
                .role(UserRole.PROFESSOR)
                .build();

        studentUser = User.builder()
                .id(UUID.randomUUID())
                .fullName("Matheus Araujo Pereira")
                .email("matheusaraujopereira@academico.ufs.br")
                .registrationNumber("20260001001")
                .role(UserRole.STUDENT)
                .build();

        otherStudentUser = User.builder()
                .id(UUID.randomUUID())
                .fullName("Outro Estudante")
                .email("outro.aluno@academico.ufs.br")
                .registrationNumber("20260001002")
                .role(UserRole.STUDENT)
                .build();

        academicClass = AcademicClass.builder()
                .id(UUID.randomUUID())
                .subjectName("Enfermagem Hospitalar")
                .classCode("T01")
                .academicPeriod("2026.1")
                .professor(professorUser)
                .isClosed(false)
                .build();

        ClinicalCaseData cc = ClinicalCaseData.builder()
                .patientName("Maria José da Silva")
                .bed("Leito 14 - Clínica Médica")
                .patientDays(5)
                .admissionNotes("Paciente admitida com sepse de foco urinário.")
                .build();

        activity = Activity.builder()
                .id(UUID.randomUUID())
                .title("Auditoria GTT - Caso 1")
                .academicClass(academicClass)
                .clinicalCaseData(cc)
                .deadline(Instant.now().plusSeconds(86400))
                .build();

        IdentifiedTriggerData trigger1 = IdentifiedTriggerData.builder()
                .triggerId(UUID.randomUUID())
                .triggerCode("M5")
                .triggerName("Aumento da Creatinina Sérica")
                .moduleCode("M")
                .isHarm(true)
                .harmSeverityLetter("F")
                .clinicalJustification("Elevação de creatinina > 3x após início de vancomicina.")
                .build();

        QualityToolsData qt = QualityToolsData.builder()
                .ishikawa(IshikawaData.builder()
                        .centralProblem("Nefrotoxicidade")
                        .methodCauses(List.of("Falta de protocolo de dosagem sérica"))
                        .build())
                .gutItems(List.of(GutItemData.builder()
                        .problem("Toxicidade renal")
                        .gravity(5).urgency(4).trend(4).build()))
                .fiveWTwoHItems(List.of(FiveWTwoHItemData.builder()
                        .what("Criar protocolo").why("Evitar dano").where("UTI")
                        .who("Farmácia").when("Imediato").how("POP").howMuch("R$ 0,00").build()))
                .pdca(PdcaData.builder()
                        .plan("Planejar monitoramento").doPhase("Executar coleta")
                        .checkPhase("Verificar taxa").actPhase("Padronizar POP").build())
                .swot(SwotData.builder()
                        .strengths(List.of("Equipe qualificada"))
                        .weaknesses(List.of("Sobrecarga"))
                        .opportunities(List.of("IHI-GTT"))
                        .threats(List.of("Rotatividade")).build())
                .brainstormingNotes(List.of("Checklist eletrônico de nefrotoxicidade"))
                .build();

        submission = ActivitySubmission.builder()
                .id(UUID.randomUUID())
                .activity(activity)
                .student(studentUser)
                .isDraft(false)
                .identifiedTriggers(List.of(trigger1))
                .qualityToolsData(qt)
                .submissionDate(Instant.now().minusSeconds(3600))
                .grade(new BigDecimal("9.50"))
                .professorFeedback("Excelente correlação de causalidade.")
                .gradedAt(Instant.now().minusSeconds(1800))
                .build();
    }

    @Test
    @DisplayName("Deve gerar PDF individual para discente autor, professor titular e administrador")
    void shouldGenerateSubmissionAuditPdfForAuthorizedUsers() {
        when(submissionRepository.findByIdWithDetails(submission.getId())).thenReturn(Optional.of(submission));

        for (User user : List.of(studentUser, professorUser, adminUser)) {
            byte[] pdf = reportExportService.generateSubmissionAuditPdf(submission.getId(), user);
            assertThat(pdf).isNotNull().isNotEmpty();
            assertThat(new String(pdf, 0, 4, StandardCharsets.US_ASCII)).isEqualTo("%PDF");
        }
    }

    @Test
    @DisplayName("Deve validar restrições de acesso e ausência de recurso no PDF individual")
    void shouldEnforceSubmissionPdfAccessAndNotFound() {
        UUID missingId = UUID.randomUUID();
        when(submissionRepository.findByIdWithDetails(missingId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> reportExportService.generateSubmissionAuditPdf(missingId, adminUser))
                .isInstanceOf(ResourceNotFoundException.class);

        when(submissionRepository.findByIdWithDetails(submission.getId())).thenReturn(Optional.of(submission));
        assertThatThrownBy(() -> reportExportService.generateSubmissionAuditPdf(submission.getId(), otherStudentUser))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("suas próprias submissões");

        assertThatThrownBy(() -> reportExportService.generateSubmissionAuditPdf(submission.getId(), otherProfessorUser))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining("turmas de outros docentes");

        AcademicClass classWithoutProf = AcademicClass.builder()
                .id(UUID.randomUUID()).subjectName("Saúde Coletiva").classCode("T03")
                .academicPeriod("2026.1").professor(null).build();
        Activity actWithoutProf = Activity.builder().id(UUID.randomUUID()).academicClass(classWithoutProf).build();
        ActivitySubmission subWithoutProf = ActivitySubmission.builder()
                .id(UUID.randomUUID()).activity(actWithoutProf).student(studentUser).build();
        when(submissionRepository.findByIdWithDetails(subWithoutProf.getId())).thenReturn(Optional.of(subWithoutProf));

        assertThatThrownBy(() -> reportExportService.generateSubmissionAuditPdf(subWithoutProf.getId(), professorUser))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Deve gerar Boletim Epidemiológico PDF filtrando rascunhos e validando RBAC")
    void shouldGenerateBulletinPdfExcludingDraftsAndEnforcingAccess() {
        ActivitySubmission draftSub = ActivitySubmission.builder()
                .id(UUID.randomUUID())
                .activity(activity)
                .student(otherStudentUser)
                .isDraft(true)
                .identifiedTriggers(List.of(IdentifiedTriggerData.builder()
                        .triggerCode("E1").moduleCode("E").triggerName("Rascunho").build()))
                .build();

        when(classRepository.findByIdWithStudents(academicClass.getId())).thenReturn(Optional.of(academicClass));
        when(submissionRepository.findFinalByClassIdWithDetails(academicClass.getId()))
                .thenReturn(List.of(submission, draftSub));

        Map<String, Long> harmMap = new HashMap<>();
        harmMap.put("F", 1L);
        ClassDashboardDTO dash = ClassDashboardDTO.builder()
                .classId(academicClass.getId())
                .className(academicClass.getFormattedName())
                .professorName(professorUser.getFullName())
                .academicPeriod("2026.1")
                .isClosed(false)
                .gttMetrics(GttMetricsDTO.builder()
                        .totalAdmissions(1).totalPatientDays(5).totalAdverseEvents(1)
                        .admissionsWithAdverseEvents(1).adverseEventsPer1000PatientDays(200.0)
                        .adverseEventsPer100Admissions(100.0).percentAdmissionsWithAdverseEvents(100.0)
                        .harmDistribution(harmMap).build())
                .pedagogicalMetrics(PedagogicalMetricsDTO.builder()
                        .totalActivities(1).totalEnrolledStudents(10).totalSubmissions(1).build())
                .build();

        when(classDashboardService.buildClassDashboard(eq(academicClass), eq(List.of(submission)))).thenReturn(dash);

        byte[] pdfProf = reportExportService.generateClassEpidemiologicalBulletinPdf(academicClass.getId(), professorUser);
        byte[] pdfAdmin = reportExportService.generateClassEpidemiologicalBulletinPdf(academicClass.getId(), adminUser);
        assertThat(new String(pdfProf, 0, 4, StandardCharsets.US_ASCII)).isEqualTo("%PDF");
        assertThat(new String(pdfAdmin, 0, 4, StandardCharsets.US_ASCII)).isEqualTo("%PDF");
        verify(classDashboardService, times(2)).buildClassDashboard(eq(academicClass), eq(List.of(submission)));
        verify(classDashboardService, never()).getClassDashboard(any(), any());

        assertThatThrownBy(() -> reportExportService.generateClassEpidemiologicalBulletinPdf(academicClass.getId(), studentUser))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> reportExportService.generateClassEpidemiologicalBulletinPdf(academicClass.getId(), otherProfessorUser))
                .isInstanceOf(AccessDeniedException.class);

        UUID missingClassId = UUID.randomUUID();
        when(classRepository.findByIdWithStudents(missingClassId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> reportExportService.generateClassEpidemiologicalBulletinPdf(missingClassId, adminUser))
                .isInstanceOf(ResourceNotFoundException.class);

        AcademicClass classWithoutProf = AcademicClass.builder()
                .id(UUID.randomUUID()).subjectName("Saúde Coletiva").classCode("T03")
                .academicPeriod("2026.1").professor(null).build();
        when(classRepository.findByIdWithStudents(classWithoutProf.getId())).thenReturn(Optional.of(classWithoutProf));
        assertThatThrownBy(() -> reportExportService.generateClassEpidemiologicalBulletinPdf(classWithoutProf.getId(), professorUser))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Deve gerar CSV de pesquisa filtrando rascunhos e validando RBAC")
    void shouldGenerateResearchCsvExcludingDraftsAndEnforcingAccess() {
        ActivitySubmission draftSub = ActivitySubmission.builder()
                .id(UUID.randomUUID())
                .activity(activity)
                .student(otherStudentUser)
                .isDraft(true)
                .build();

        when(classRepository.findByIdWithStudents(academicClass.getId())).thenReturn(Optional.of(academicClass));
        when(submissionRepository.findFinalByClassIdWithDetails(academicClass.getId()))
                .thenReturn(List.of(submission, draftSub));

        byte[] csvBytes = reportExportService.generateClassResearchCsv(academicClass.getId(), professorUser);
        String csv = new String(csvBytes, StandardCharsets.UTF_8);

        assertThat(csv.charAt(0)).isEqualTo('\uFEFF');
        assertThat(csv).contains("Matheus Araujo Pereira");
        assertThat(csv).doesNotContain("Outro Estudante");
        assertThat(csv).doesNotContain("outro.aluno@academico.ufs.br");

        assertThatThrownBy(() -> reportExportService.generateClassResearchCsv(academicClass.getId(), studentUser))
                .isInstanceOf(AccessDeniedException.class);

        UUID missingClassId = UUID.randomUUID();
        when(classRepository.findByIdWithStudents(missingClassId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> reportExportService.generateClassResearchCsv(missingClassId, adminUser))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Deve propagar BusinessException quando o construtor de PDF falhar internamente")
    void shouldPropagateBusinessExceptionFromPdfBuilders() {
        ActivitySubmission mockSub = mock(ActivitySubmission.class);
        when(mockSub.getId()).thenReturn(UUID.randomUUID());
        when(mockSub.getStudent()).thenReturn(studentUser);
        when(mockSub.getActivity()).thenThrow(new RuntimeException("Simulated error"));
        when(submissionRepository.findByIdWithDetails(mockSub.getId())).thenReturn(Optional.of(mockSub));

        assertThatThrownBy(() -> reportExportService.generateSubmissionAuditPdf(mockSub.getId(), studentUser))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Falha ao gerar relatório de auditoria em PDF");
    }

    @Test
    @DisplayName("Deve exportar concordância diagnóstica no CSV e Boletim PDF quando atividade possuir gabarito")
    void shouldExportConcordanceInCsvAndBulletinPdfWhenGoldStandardConfigured() throws Exception {
        activity.setExpectedTriggers(List.of(
                ExpectedTriggerData.builder()
                        .triggerCode("M5")
                        .expectedSeverityCode("F")
                        .clinicalRationale("Nefrotoxicidade por vancomicina")
                        .build()
        ));

        when(classRepository.findByIdWithStudents(academicClass.getId())).thenReturn(Optional.of(academicClass));
        when(submissionRepository.findFinalByClassIdWithDetails(academicClass.getId()))
                .thenReturn(List.of(submission));

        ClassDashboardDTO dash = ClassDashboardDTO.builder()
                .classId(academicClass.getId())
                .className(academicClass.getFormattedName())
                .professorName(professorUser.getFullName())
                .academicPeriod("2026.1")
                .isClosed(false)
                .gttMetrics(GttMetricsDTO.builder()
                        .totalAdmissions(1).totalPatientDays(5).totalAdverseEvents(1)
                        .admissionsWithAdverseEvents(1).adverseEventsPer1000PatientDays(200.0)
                        .adverseEventsPer100Admissions(100.0).percentAdmissionsWithAdverseEvents(100.0)
                        .harmDistribution(Map.of("F", 1L)).build())
                .pedagogicalMetrics(PedagogicalMetricsDTO.builder()
                        .totalActivities(1).totalEnrolledStudents(10).totalSubmissions(1).build())
                .build();
        when(classDashboardService.buildClassDashboard(eq(academicClass), eq(List.of(submission)))).thenReturn(dash);

        byte[] csvBytes = reportExportService.generateClassResearchCsv(academicClass.getId(), professorUser);
        String csv = new String(csvBytes, StandardCharsets.UTF_8);
        assertThat(csv).contains(",Sim,1,0,0,100.00,100.00,100.00,100.00");

        byte[] pdfBytes = reportExportService.generateClassEpidemiologicalBulletinPdf(academicClass.getId(), professorUser);
        StringBuilder pdfText = new StringBuilder();
        try (PdfReader reader = new PdfReader(pdfBytes)) {
            PdfTextExtractor extractor = new PdfTextExtractor(reader);
            for (int page = 1; page <= reader.getNumberOfPages(); page++) {
                pdfText.append(extractor.getTextFromPage(page)).append('\n');
            }
        }
        assertThat(pdfText.toString())
                .contains("6. CONCORDÂNCIA DIAGNÓSTICA FRENTE AO PADRÃO-OURO (IHI-GTT)")
                .contains("100,00%");
    }
}
