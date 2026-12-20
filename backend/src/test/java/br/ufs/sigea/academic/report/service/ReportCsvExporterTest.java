package br.ufs.sigea.academic.report.service;

import br.ufs.sigea.academic.activity.domain.Activity;
import br.ufs.sigea.academic.activity.domain.ActivitySubmission;
import br.ufs.sigea.academic.activity.domain.data.ClinicalCaseData;
import br.ufs.sigea.academic.activity.domain.data.ExpectedTriggerData;
import br.ufs.sigea.academic.activity.domain.data.GutItemData;
import br.ufs.sigea.academic.activity.domain.data.IdentifiedTriggerData;
import br.ufs.sigea.academic.activity.domain.data.IshikawaData;
import br.ufs.sigea.academic.activity.domain.data.QualityToolsData;
import br.ufs.sigea.academic.activity.service.DiagnosticConcordanceCalculator;
import br.ufs.sigea.academic.clazz.domain.AcademicClass;
import br.ufs.sigea.user.domain.User;
import br.ufs.sigea.user.domain.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ReportCsvExporterTest {

    private ReportCsvExporter exporter;
    private AcademicClass academicClass;
    private User studentUser;

    @BeforeEach
    void setUp() {
        exporter = new ReportCsvExporter(new DiagnosticConcordanceCalculator());

        User professor = User.builder()
                .id(UUID.randomUUID())
                .fullName("Profª. Dra. Ana Waleska")
                .email("anawaleska@academico.ufs.br")
                .role(UserRole.PROFESSOR)
                .build();

        studentUser = User.builder()
                .id(UUID.randomUUID())
                .fullName("Matheus Araujo Pereira")
                .email("matheusaraujopereira@academico.ufs.br")
                .registrationNumber("20260001001")
                .role(UserRole.STUDENT)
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
    @DisplayName("Deve exportar CSV excluindo rascunhos (isDraft = true) e preservando colunas científicas")
    void shouldExportCsvExcludingDraftSubmissions() {
        Activity activity = Activity.builder()
                .id(UUID.randomUUID())
                .title("Caso \"Crítico\" de UTI")
                .academicClass(academicClass)
                .clinicalCaseData(ClinicalCaseData.builder()
                        .patientName("Maria Silva")
                        .bed("Leito 04")
                        .patientDays(7)
                        .build())
                .deadline(Instant.now().plusSeconds(3600))
                .build();

        ActivitySubmission finalSub = ActivitySubmission.builder()
                .id(UUID.randomUUID())
                .activity(activity)
                .student(studentUser)
                .isDraft(false)
                .submissionDate(Instant.now())
                .grade(new BigDecimal("9.50"))
                .gradedAt(Instant.now())
                .identifiedTriggers(List.of(
                        IdentifiedTriggerData.builder()
                                .triggerCode("M5").isHarm(true).harmSeverityLetter("F").build(),
                        IdentifiedTriggerData.builder()
                                .triggerCode("C7").isHarm(false).harmSeverityLetter("C").build()))
                .qualityToolsData(QualityToolsData.builder()
                        .ishikawa(IshikawaData.builder()
                                .methodCauses(List.of("Causa 1"))
                                .machineCauses(null)
                                .build())
                        .gutItems(List.of(
                                GutItemData.builder().problem("A").gravity(5).urgency(5).trend(5).build(),
                                GutItemData.builder().problem("B").gravity(1).urgency(1).trend(1).build()))
                        .build())
                .build();

        User draftStudent = User.builder()
                .id(UUID.randomUUID())
                .fullName("Aluno Rascunho Exclusivo")
                .email("rascunho@academico.ufs.br")
                .registrationNumber("20269999999")
                .role(UserRole.STUDENT)
                .build();

        ActivitySubmission draftSub = ActivitySubmission.builder()
                .id(UUID.randomUUID())
                .activity(activity)
                .student(draftStudent)
                .isDraft(true)
                .submissionDate(Instant.now())
                .build();

        byte[] bytes = exporter.exportClassResearchCsv(academicClass, List.of(finalSub, draftSub));
        String csv = new String(bytes, StandardCharsets.UTF_8);

        assertThat(csv.charAt(0)).isEqualTo('\uFEFF');
        assertThat(csv).contains("submission_id,turma,semestre,docente_responsavel,aluno_nome");
        assertThat(csv).contains("gabarito_configurado,concordancia_vp,concordancia_fp,concordancia_fn,"
                + "concordancia_gravidade_ncc_merp_pct,concordancia_precisao_pct,"
                + "concordancia_sensibilidade_pct,concordancia_f1_score_pct");
        assertThat(csv).contains("Matheus Araujo Pereira");
        assertThat(csv).contains("\"\"Crítico\"\"");
        assertThat(csv).contains("M5;C7");
        assertThat(csv).contains("9.50");
        assertThat(csv).contains(",Não,,,,,,,");
        assertThat(csv).doesNotContain("Aluno Rascunho Exclusivo");
        assertThat(csv).doesNotContain("rascunho@academico.ufs.br");
    }

    @Test
    @DisplayName("Deve exportar colunas de concordância diagnóstica quando houver gabarito e vazias quando ausente")
    void shouldExportConcordanceMetricsWhenGoldStandardIsConfigured() {
        Activity withGoldStandard = Activity.builder()
                .id(UUID.randomUUID())
                .title("Caso Com Gabarito")
                .academicClass(academicClass)
                .clinicalCaseData(ClinicalCaseData.builder()
                        .patientName("José Santos")
                        .bed("Leito 08")
                        .patientDays(6)
                        .build())
                .expectedTriggers(List.of(
                        ExpectedTriggerData.builder()
                                .triggerCode("M5")
                                .expectedSeverityCode("F")
                                .clinicalRationale("Lesão renal aguda")
                                .build(),
                        ExpectedTriggerData.builder()
                                .triggerCode("C7")
                                .expectedSeverityCode("E")
                                .clinicalRationale("Queda com lesão leve")
                                .build()))
                .deadline(Instant.now().plusSeconds(3600))
                .build();

        Activity withoutGoldStandard = Activity.builder()
                .id(UUID.randomUUID())
                .title("Caso Sem Gabarito")
                .academicClass(academicClass)
                .clinicalCaseData(ClinicalCaseData.builder()
                        .patientName("Ana Costa")
                        .bed("Leito 02")
                        .patientDays(3)
                        .build())
                .expectedTriggers(null)
                .deadline(Instant.now().plusSeconds(3600))
                .build();

        ActivitySubmission subWithGoldStandard = ActivitySubmission.builder()
                .id(UUID.randomUUID())
                .activity(withGoldStandard)
                .student(studentUser)
                .isDraft(false)
                .submissionDate(Instant.now())
                .identifiedTriggers(List.of(
                        IdentifiedTriggerData.builder()
                                .triggerCode("M5").isHarm(true).harmSeverityLetter("F").build(),
                        IdentifiedTriggerData.builder()
                                .triggerCode("S1").isHarm(true).harmSeverityLetter("E").build()))
                .build();

        ActivitySubmission subWithoutGoldStandard = ActivitySubmission.builder()
                .id(UUID.randomUUID())
                .activity(withoutGoldStandard)
                .student(studentUser)
                .isDraft(false)
                .submissionDate(Instant.now())
                .identifiedTriggers(List.of(
                        IdentifiedTriggerData.builder()
                                .triggerCode("C1").isHarm(false).harmSeverityLetter("B").build()))
                .build();

        byte[] bytes = exporter.exportClassResearchCsv(
                academicClass, List.of(subWithGoldStandard, subWithoutGoldStandard));
        String csv = new String(bytes, StandardCharsets.UTF_8);
        List<String> lines = csv.lines().filter(line -> !line.isBlank()).toList();

        assertThat(lines).hasSize(3);
        assertThat(lines.get(0).split(",", -1)).hasSize(31);
        assertThat(lines.get(1)).endsWith(",Sim,1,1,1,100.00,50.00,50.00,50.00");
        assertThat(lines.get(2)).endsWith(",Não,,,,,,,");
    }

    @Test
    @DisplayName("Deve exportar CSV tratando campos nulos, submissão não avaliada e ausência de dano")
    void shouldExportSparseSubmissionsCleanly() {
        Activity noCaseActivity = Activity.builder()
                .id(UUID.randomUUID())
                .title("Atividade Sem Prontuário")
                .academicClass(academicClass)
                .clinicalCaseData(null)
                .deadline(null)
                .build();

        Activity nullFieldsCaseActivity = Activity.builder()
                .id(UUID.randomUUID())
                .title("Atividade Com Campos Nulos")
                .academicClass(academicClass)
                .clinicalCaseData(ClinicalCaseData.builder().patientName(null).bed(null).patientDays(null).build())
                .deadline(Instant.now())
                .build();

        User unregStudent = User.builder()
                .id(UUID.randomUUID())
                .fullName("Aluno Sem Registro")
                .email("sem.reg@academico.ufs.br")
                .registrationNumber(null)
                .role(UserRole.STUDENT)
                .build();

        ActivitySubmission sparse1 = ActivitySubmission.builder()
                .id(UUID.randomUUID())
                .activity(noCaseActivity)
                .student(unregStudent)
                .isDraft(false)
                .identifiedTriggers(null)
                .qualityToolsData(null)
                .submissionDate(null)
                .grade(null)
                .gradedAt(null)
                .build();

        ActivitySubmission sparse2 = ActivitySubmission.builder()
                .id(UUID.randomUUID())
                .activity(nullFieldsCaseActivity)
                .student(unregStudent)
                .isDraft(false)
                .identifiedTriggers(List.of(
                        IdentifiedTriggerData.builder().triggerCode("C1").isHarm(false).harmSeverityLetter(" ").build(),
                        IdentifiedTriggerData.builder().triggerCode("C2").isHarm(null).harmSeverityLetter(null).build()))
                .qualityToolsData(QualityToolsData.builder().ishikawa(null).gutItems(null).build())
                .submissionDate(Instant.now())
                .grade(null)
                .gradedAt(null)
                .build();

        byte[] bytes = exporter.exportClassResearchCsv(academicClass, List.of(sparse1, sparse2));
        String csv = new String(bytes, StandardCharsets.UTF_8);

        assertThat(csv).contains("Aluno Sem Registro");
        assertThat(csv).contains("SEM_DANO");
        assertThat(csv).contains("NAO");
    }
}
