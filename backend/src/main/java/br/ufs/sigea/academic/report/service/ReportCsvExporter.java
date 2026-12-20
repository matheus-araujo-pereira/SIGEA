package br.ufs.sigea.academic.report.service;

import br.ufs.sigea.academic.activity.domain.ActivitySubmission;
import br.ufs.sigea.academic.activity.domain.data.GutItemData;
import br.ufs.sigea.academic.activity.domain.data.IdentifiedTriggerData;
import br.ufs.sigea.academic.activity.domain.data.IshikawaData;
import br.ufs.sigea.academic.activity.dto.DiagnosticConcordanceDTO;
import br.ufs.sigea.academic.activity.service.DiagnosticConcordanceCalculator;
import br.ufs.sigea.academic.clazz.domain.AcademicClass;
import br.ufs.sigea.common.util.CsvExportUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Exportador especializado para geração da base de dados brutos da turma em formato CSV
 * (RFC 4180 / UTF-8 com BOM) para pesquisas científicas e bioestatística (SPSS, R e Python).
 */
@Component
@RequiredArgsConstructor
public class ReportCsvExporter {

    private final DiagnosticConcordanceCalculator concordanceCalculator;

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter
            .ofPattern("dd/MM/yyyy HH:mm")
            .withZone(ZoneId.of("America/Maceio"))
            .withLocale(Locale.of("pt", "BR"));

    /**
     * Exporta os dados das submissões definitivas de uma turma acadêmica em formato CSV.
     * Rascunhos em andamento ({@code isDraft = true}) são excluídos defensivamente.
     *
     * @param academicClass Turma acadêmica consultada
     * @param submissions   Lista de submissões da turma
     * @return Array de bytes UTF-8 com BOM contendo o dataset de pesquisa
     */
    public byte[] exportClassResearchCsv(AcademicClass academicClass, List<ActivitySubmission> submissions) {
        List<ActivitySubmission> finalSubmissions = submissions.stream()
                .filter(s -> !Boolean.TRUE.equals(s.getIsDraft()))
                .toList();

        CsvExportUtil csv = CsvExportUtil.create().header(
                "submission_id", "turma", "semestre", "docente_responsavel", "aluno_nome", "aluno_email", "aluno_matricula",
                "atividade_titulo", "data_submissao", "prazo_atividade", "nota", "avaliado", "data_avaliacao",
                "paciente_nome", "paciente_leito", "dias_paciente",
                "qtd_gatilhos_detectados", "codigos_gatilhos", "possui_evento_adverso", "maior_gravidade_ncc_merp",
                "qtd_causas_ishikawa", "qtd_itens_gut", "maior_escore_gut",
                "gabarito_configurado", "concordancia_vp", "concordancia_fp", "concordancia_fn",
                "concordancia_gravidade_ncc_merp_pct", "concordancia_precisao_pct",
                "concordancia_sensibilidade_pct", "concordancia_f1_score_pct"
        );

        for (ActivitySubmission sub : finalSubmissions) {
            var cc = sub.getActivity().getClinicalCaseData();
            var triggers = sub.getIdentifiedTriggers() != null ? sub.getIdentifiedTriggers() : List.<IdentifiedTriggerData>of();

            boolean hasHarm = triggers.stream().anyMatch(t -> Boolean.TRUE.equals(t.getIsHarm()));
            String triggerCodes = triggers.stream()
                    .map(IdentifiedTriggerData::getTriggerCode)
                    .collect(Collectors.joining(";"));

            String highestSeverity = triggers.stream()
                    .map(IdentifiedTriggerData::getHarmSeverityLetter)
                    .filter(h -> h != null && !h.isBlank())
                    .map(h -> h.toUpperCase().trim())
                    .max(Comparator.naturalOrder())
                    .orElse("SEM_DANO");

            int ishikawaCount = 0;
            int gutCount = 0;
            int maxGutScore = 0;

            if (sub.getQualityToolsData() != null) {
                ishikawaCount = countIshikawaCauses(sub.getQualityToolsData().getIshikawa());

                var gutList = sub.getQualityToolsData().getGutItems();
                if (gutList != null) {
                    gutCount = gutList.size();
                    for (GutItemData g : gutList) {
                        int s = g.getScore();
                        if (s > maxGutScore) {
                            maxGutScore = s;
                        }
                    }
                }
            }

            String patientName = cc != null && cc.getPatientName() != null ? cc.getPatientName() : "";
            String patientBed = cc != null && cc.getBed() != null ? cc.getBed() : "";
            int patientDays = cc != null && cc.getPatientDays() != null ? cc.getPatientDays() : 1;

            DiagnosticConcordanceDTO concordance = concordanceCalculator.calculate(
                    sub.getActivity().getExpectedTriggers(),
                    sub.getIdentifiedTriggers()
            );

            String hasGoldStandard = "Não";
            String truePositives = "";
            String falsePositives = "";
            String falseNegatives = "";
            String severityConcordance = "";
            String precision = "";
            String recall = "";
            String f1Score = "";

            if (concordance != null) {
                hasGoldStandard = "Sim";
                truePositives = String.valueOf(concordance.getTruePositiveCount());
                falsePositives = String.valueOf(concordance.getFalsePositiveCount());
                falseNegatives = String.valueOf(concordance.getFalseNegativeCount());
                severityConcordance = formatPercent(concordance.getSeverityConcordancePercent());
                precision = formatPercent(concordance.getPrecisionPercent());
                recall = formatPercent(concordance.getRecallPercent());
                f1Score = formatPercent(concordance.getF1ScorePercent());
            }

            csv.addRow(
                    sub.getId().toString(),
                    academicClass.getFormattedName(),
                    academicClass.getAcademicPeriod(),
                    academicClass.getProfessor().getFullName(),
                    sub.getStudent().getFullName(),
                    sub.getStudent().getEmail(),
                    sub.getStudent().getRegistrationNumber() != null ? sub.getStudent().getRegistrationNumber() : "",
                    sub.getActivity().getTitle(),
                    formatInstant(sub.getSubmissionDate()),
                    formatInstant(sub.getActivity().getDeadline()),
                    sub.isGraded() ? String.format(Locale.US, "%.2f", sub.getGrade()) : "",
                    sub.isGraded() ? "SIM" : "NAO",
                    sub.getGradedAt() != null ? formatInstant(sub.getGradedAt()) : "",
                    patientName,
                    patientBed,
                    patientDays,
                    triggers.size(),
                    triggerCodes,
                    hasHarm ? "SIM" : "NAO",
                    highestSeverity,
                    ishikawaCount,
                    gutCount,
                    maxGutScore,
                    hasGoldStandard,
                    truePositives,
                    falsePositives,
                    falseNegatives,
                    severityConcordance,
                    precision,
                    recall,
                    f1Score
            );
        }

        return csv.toByteArray();
    }

    private String formatPercent(double value) {
        return String.format(Locale.US, "%.2f", value);
    }

    private String formatInstant(Instant instant) {
        if (instant == null) {
            return "—";
        }
        return DATE_TIME_FORMATTER.format(instant);
    }

    private int countIshikawaCauses(IshikawaData ishi) {
        if (ishi == null) {
            return 0;
        }
        return countNonNull(ishi.getMethodCauses())
                + countNonNull(ishi.getMachineCauses())
                + countNonNull(ishi.getMeasurementCauses())
                + countNonNull(ishi.getEnvironmentCauses())
                + countNonNull(ishi.getManpowerCauses())
                + countNonNull(ishi.getMaterialCauses());
    }

    private int countNonNull(List<?> list) {
        return list != null ? list.size() : 0;
    }
}
