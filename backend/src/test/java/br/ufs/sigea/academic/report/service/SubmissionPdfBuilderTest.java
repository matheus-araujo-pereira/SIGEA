package br.ufs.sigea.academic.report.service;

import br.ufs.sigea.academic.activity.domain.Activity;
import br.ufs.sigea.academic.activity.domain.ActivitySubmission;
import br.ufs.sigea.academic.activity.domain.data.ClinicalCaseData;
import br.ufs.sigea.academic.activity.domain.data.FiveWTwoHItemData;
import br.ufs.sigea.academic.activity.domain.data.GutItemData;
import br.ufs.sigea.academic.activity.domain.data.IdentifiedTriggerData;
import br.ufs.sigea.academic.activity.domain.data.IshikawaData;
import br.ufs.sigea.academic.activity.domain.data.PdcaData;
import br.ufs.sigea.academic.activity.domain.data.QualityToolsData;
import br.ufs.sigea.academic.activity.domain.data.SwotData;
import br.ufs.sigea.academic.clazz.domain.AcademicClass;
import br.ufs.sigea.common.exception.BusinessException;
import br.ufs.sigea.user.domain.User;
import br.ufs.sigea.user.domain.UserRole;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SubmissionPdfBuilderTest {

    private SubmissionPdfBuilder builder;
    private AcademicClass academicClass;
    private User studentUser;

    @BeforeEach
    void setUp() {
        builder = new SubmissionPdfBuilder(new PdfLayoutHelper());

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
    @DisplayName("Deve gerar PDF individual contendo todas as 6 Ferramentas da Qualidade (Ishikawa, GUT, 5W2H, PDCA, SWOT e Brainstorming)")
    void shouldBuildPdfWithAllSixQualityTools() throws Exception {
        Activity activity = Activity.builder()
                .id(UUID.randomUUID())
                .title("Auditoria GTT - Caso Completo")
                .academicClass(academicClass)
                .clinicalCaseData(ClinicalCaseData.builder()
                        .patientName("Maria José da Silva")
                        .bed("Leito 14")
                        .patientDays(5)
                        .admissionNotes("Sepse de foco urinário.")
                        .build())
                .deadline(Instant.now().plusSeconds(86400))
                .build();

        QualityToolsData qt = QualityToolsData.builder()
                .ishikawa(IshikawaData.builder()
                        .centralProblem("Nefrotoxicidade por antimicrobiano")
                        .methodCauses(List.of("Ausência de protocolo de vancocinemia"))
                        .machineCauses(List.of("Bomba infusora descalibrada"))
                        .measurementCauses(List.of("Atraso na coleta de creatinina"))
                        .environmentCauses(List.of("Sobrecarga noturna"))
                        .manpowerCauses(List.of("Subdimensionamento"))
                        .materialCauses(List.of())
                        .build())
                .gutItems(List.of(GutItemData.builder()
                        .problem("Toxicidade renal")
                        .gravity(5).urgency(4).trend(4)
                        .build()))
                .fiveWTwoHItems(List.of(FiveWTwoHItemData.builder()
                        .what("Implantar protocolo sérico")
                        .why("Reduzir lesão renal aguda")
                        .where("UTI Adulto")
                        .who("Farmácia Clínica")
                        .when("30 dias")
                        .how("Revisão de POP")
                        .howMuch("R$ 0,00")
                        .build()))
                .pdca(PdcaData.builder()
                        .plan("Definir gatilho de monitoramento renal em 48h")
                        .doPhase("Capacitar equipe assistencial no novo POP")
                        .checkPhase("Auditar 100% das prescrições de vancomicina")
                        .actPhase("Padronizar alerta eletrônico no prontuário")
                        .build())
                .swot(SwotData.builder()
                        .strengths(List.of("Equipe engajada em segurança do paciente"))
                        .weaknesses(List.of("Falta de integração laboratorial"))
                        .opportunities(List.of("Implantação da metodologia IHI-GTT"))
                        .threats(List.of("Alta rotatividade de plantonistas"))
                        .build())
                .brainstormingNotes(Arrays.asList("Checklist beira-leito", " ", null, "Alerta automático de creatinina"))
                .build();

        ActivitySubmission submission = ActivitySubmission.builder()
                .id(UUID.randomUUID())
                .activity(activity)
                .student(studentUser)
                .identifiedTriggers(List.of(
                        IdentifiedTriggerData.builder()
                                .triggerCode("M5").moduleCode("M")
                                .triggerName("Elevação de creatinina")
                                .isHarm(true).harmSeverityLetter("F")
                                .clinicalJustification("Lesão renal pós-vancomicina.")
                                .build(),
                        IdentifiedTriggerData.builder()
                                .triggerCode("C7").moduleCode("C")
                                .triggerName("Queda do paciente")
                                .isHarm(false).harmSeverityLetter(null)
                                .clinicalJustification("Sem dano.")
                                .build()))
                .qualityToolsData(qt)
                .submissionDate(Instant.now().minusSeconds(3600))
                .grade(new BigDecimal("9.50"))
                .gradedAt(Instant.now().minusSeconds(1800))
                .professorFeedback("Excelente análise completa das 6 ferramentas.")
                .build();

        byte[] pdf = builder.build(submission);
        assertThat(pdf).isNotEmpty();
        assertThat(new String(pdf, 0, 4, StandardCharsets.US_ASCII)).isEqualTo("%PDF");

        String text = extractAllText(pdf);
        assertThat(text).contains("A. Diagrama de Causa e Efeito (Ishikawa 6M):");
        assertThat(text).contains("Nefrotoxicidade por antimicrobiano");
        assertThat(text).contains("B. Matriz de Priorização GUT");
        assertThat(text).contains("C. Plano de Ação 5W2H:");
        assertThat(text).contains("D. Ciclo de Melhoria Contínua (PDCA / PDSA):");
        assertThat(text).contains("Definir gatilho de monitoramento renal em 48h");
        assertThat(text).contains("Padronizar alerta eletrônico no prontuário");
        assertThat(text).contains("E. Matriz SWOT (FOFA");
        assertThat(text).contains("Equipe engajada em segurança do paciente");
        assertThat(text).contains("Alta rotatividade de plantonistas");
        assertThat(text).contains("F. Brainstorming (Chuva de Ideias):");
        assertThat(text).contains("Checklist beira-leito");
        assertThat(text).contains("Alerta automático de creatinina");
    }

    @Test
    @DisplayName("Deve manter compatibilidade retroativa com PDCA/SWOT parciais, campos nulos e Ishikawa apenas com problema central")
    void shouldHandlePartialToolsAndLegacyNullFields() throws Exception {
        Activity activity = Activity.builder()
                .id(UUID.randomUUID())
                .title("Caso Parcial")
                .academicClass(academicClass)
                .clinicalCaseData(ClinicalCaseData.builder()
                        .patientName(null)
                        .bed(null)
                        .patientDays(null)
                        .admissionNotes("   ")
                        .build())
                .deadline(Instant.now())
                .build();

        QualityToolsData partialQt = QualityToolsData.builder()
                .ishikawa(IshikawaData.builder()
                        .centralProblem("Queda no corredor")
                        .methodCauses(null)
                        .machineCauses(List.of())
                        .measurementCauses(null)
                        .environmentCauses(null)
                        .manpowerCauses(null)
                        .materialCauses(null)
                        .build())
                .gutItems(null)
                .fiveWTwoHItems(List.of())
                .pdca(PdcaData.builder()
                        .plan("Revisar sinalização de piso")
                        .doPhase(null)
                        .checkPhase("  ")
                        .actPhase(null)
                        .build())
                .swot(SwotData.builder()
                        .strengths(null)
                        .weaknesses(List.of("Iluminação insuficiente"))
                        .opportunities(List.of())
                        .threats(Arrays.asList(null, " "))
                        .build())
                .brainstormingNotes(null)
                .build();

        ActivitySubmission sub = ActivitySubmission.builder()
                .id(UUID.randomUUID())
                .activity(activity)
                .student(studentUser)
                .identifiedTriggers(List.of())
                .qualityToolsData(partialQt)
                .submissionDate(Instant.now())
                .grade(null)
                .gradedAt(null)
                .professorFeedback("   ")
                .build();

        byte[] pdf = builder.build(sub);
        String text = extractAllText(pdf);
        assertThat(text).contains("Queda no corredor");
        assertThat(text).contains("Nenhuma causa apontada.");
        assertThat(text).contains("Revisar sinalização de piso");
        assertThat(text).contains("Não preenchido.");
        assertThat(text).contains("Iluminação insuficiente");
        assertThat(text).contains("Nenhum fator apontado.");
        assertThat(text).doesNotContain("F. Brainstorming");
    }

    @Test
    @DisplayName("Deve renderizar mensagem padrão quando todas as 6 ferramentas forem nulas ou vazias (submissões legadas)")
    void shouldHandleEmptyAndNullQualityToolsGracefully() throws Exception {
        Activity minimalActivity = Activity.builder()
                .id(UUID.randomUUID())
                .title("Caso Legado")
                .academicClass(academicClass)
                .clinicalCaseData(null)
                .deadline(null)
                .build();

        User unregStudent = User.builder()
                .id(UUID.randomUUID())
                .fullName("Aluno Sem Matrícula")
                .email("sem.matricula@academico.ufs.br")
                .registrationNumber(null)
                .role(UserRole.STUDENT)
                .build();

        ActivitySubmission nullQtSub = ActivitySubmission.builder()
                .id(UUID.randomUUID())
                .activity(minimalActivity)
                .student(unregStudent)
                .identifiedTriggers(null)
                .qualityToolsData(null)
                .submissionDate(null)
                .grade(null)
                .professorFeedback(null)
                .gradedAt(null)
                .build();

        String nullQtText = extractAllText(builder.build(nullQtSub));
        assertThat(nullQtText).contains("Nenhuma ferramenta da qualidade foi preenchida nesta submissão.");

        QualityToolsData emptyQt = QualityToolsData.builder()
                .ishikawa(IshikawaData.builder()
                        .centralProblem("   ")
                        .methodCauses(List.of())
                        .machineCauses(null)
                        .measurementCauses(null)
                        .environmentCauses(null)
                        .manpowerCauses(null)
                        .materialCauses(null)
                        .build())
                .gutItems(List.of())
                .fiveWTwoHItems(null)
                .pdca(PdcaData.builder().plan(null).doPhase(" ").checkPhase(null).actPhase("").build())
                .swot(SwotData.builder().strengths(List.of()).weaknesses(null).opportunities(List.of(" ")).threats(null).build())
                .brainstormingNotes(List.of("   "))
                .build();

        ActivitySubmission emptyQtSub = ActivitySubmission.builder()
                .id(UUID.randomUUID())
                .activity(minimalActivity)
                .student(unregStudent)
                .identifiedTriggers(List.of())
                .qualityToolsData(emptyQt)
                .build();

        String emptyQtText = extractAllText(builder.build(emptyQtSub));
        assertThat(emptyQtText).contains("Nenhuma ferramenta da qualidade foi preenchida nesta submissão.");

        // Também cobre null explícito para ishikawa, pdca e swot dentro de QualityToolsData não-nulo
        QualityToolsData allNullFieldsQt = QualityToolsData.builder()
                .ishikawa(null)
                .gutItems(null)
                .fiveWTwoHItems(null)
                .pdca(null)
                .swot(null)
                .brainstormingNotes(null)
                .build();

        ActivitySubmission allNullFieldsSub = ActivitySubmission.builder()
                .id(UUID.randomUUID())
                .activity(minimalActivity)
                .student(unregStudent)
                .qualityToolsData(allNullFieldsQt)
                .build();

        String allNullText = extractAllText(builder.build(allNullFieldsSub));
        assertThat(allNullText).contains("Nenhuma ferramenta da qualidade foi preenchida nesta submissão.");

        // Também cobre Ishikawa com centralProblem nulo mas com causas preenchidas
        QualityToolsData causesOnlyIshikawaQt = QualityToolsData.builder()
                .ishikawa(IshikawaData.builder()
                        .centralProblem(null)
                        .methodCauses(List.of("Falta de checagem dupla"))
                        .build())
                .pdca(null)
                .swot(null)
                .build();

        ActivitySubmission causesOnlySub = ActivitySubmission.builder()
                .id(UUID.randomUUID())
                .activity(minimalActivity)
                .student(unregStudent)
                .qualityToolsData(causesOnlyIshikawaQt)
                .build();

        String causesOnlyText = extractAllText(builder.build(causesOnlySub));
        assertThat(causesOnlyText).contains("Falta de checagem dupla");
        assertThat(causesOnlyText).doesNotContain("Problema Central (Efeito)");
    }

    @Test
    @DisplayName("Deve lançar BusinessException quando ocorrer erro interno na geração do PDF")
    void shouldThrowBusinessExceptionOnInternalError() {
        ActivitySubmission broken = mock(ActivitySubmission.class);
        when(broken.getActivity()).thenThrow(new RuntimeException("Erro simulado"));

        assertThatThrownBy(() -> builder.build(broken))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Falha ao gerar relatório de auditoria em PDF");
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
