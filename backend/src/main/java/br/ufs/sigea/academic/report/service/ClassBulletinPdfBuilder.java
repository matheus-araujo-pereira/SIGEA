package br.ufs.sigea.academic.report.service;

import br.ufs.sigea.academic.activity.domain.ActivitySubmission;
import br.ufs.sigea.academic.activity.domain.data.IdentifiedTriggerData;
import br.ufs.sigea.academic.activity.dto.DiagnosticConcordanceDTO;
import br.ufs.sigea.academic.activity.service.DiagnosticConcordanceCalculator;
import br.ufs.sigea.academic.clazz.domain.AcademicClass;
import br.ufs.sigea.academic.dashboard.dto.ClassDashboardDTO;
import br.ufs.sigea.academic.dashboard.dto.GttMetricsDTO;
import br.ufs.sigea.academic.dashboard.dto.PedagogicalMetricsDTO;
import br.ufs.sigea.common.exception.BusinessException;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.PageSize;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Construtor especializado para emissão do Boletim Epidemiológico de Eventos Adversos (IHI-GTT)
 * consolidado da turma acadêmica em PDF, considerando exclusivamente submissões definitivas.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ClassBulletinPdfBuilder {

    private final PdfLayoutHelper layout;
    private final DiagnosticConcordanceCalculator concordanceCalculator;

    /**
     * Constrói o boletim epidemiológico PDF de uma turma com indicadores IHI-GTT,
     * distribuição NCC MERP, distribuição por módulo, ranking dos gatilhos mais prevalentes
     * e, quando houver gabarito padrão-ouro configurado, a seção de concordância diagnóstica.
     *
     * @param academicClass Turma acadêmica consultada
     * @param dashboard     Indicadores epidemiológicos e pedagógicos consolidados
     * @param submissions   Lista de submissões da turma (rascunhos são filtrados defensivamente)
     * @return Array de bytes do documento PDF gerado
     * @throws BusinessException Em caso de falha interna na montagem do PDF
     */
    public byte[] build(AcademicClass academicClass, ClassDashboardDTO dashboard, List<ActivitySubmission> submissions) {
        GttMetricsDTO gtt = dashboard.getGttMetrics();

        Map<String, Long> modDist = initializeModuleDistribution();
        Map<String, TriggerOccurrence> triggerMap = new HashMap<>();
        ConcordanceSummary concordanceSummary = new ConcordanceSummary();

        for (ActivitySubmission s : submissions) {
            if (Boolean.TRUE.equals(s.getIsDraft())) {
                continue;
            }
            if (s.getIdentifiedTriggers() != null) {
                for (IdentifiedTriggerData t : s.getIdentifiedTriggers()) {
                    if (t.getModuleCode() != null) {
                        modDist.put(t.getModuleCode(), modDist.getOrDefault(t.getModuleCode(), 0L) + 1);
                    }
                    if (t.getTriggerCode() != null) {
                        triggerMap.computeIfAbsent(t.getTriggerCode(), k ->
                                        new TriggerOccurrence(t.getTriggerCode(), t.getTriggerName(), t.getModuleCode(), 0))
                                .count++;
                    }
                }
            }
            if (s.getActivity() != null) {
                DiagnosticConcordanceDTO concordance = concordanceCalculator.calculate(
                        s.getActivity().getExpectedTriggers(),
                        s.getIdentifiedTriggers()
                );
                if (concordance != null) {
                    concordanceSummary.add(concordance);
                }
            }
        }

        List<TriggerOccurrence> topTriggers = triggerMap.values().stream()
                .sorted(Comparator.comparingInt((TriggerOccurrence o) -> o.count).reversed())
                .limit(10)
                .toList();

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 32, 32, 32, 32);
            PdfWriter.getInstance(document, out);
            document.open();

            layout.addInstitutionalHeader(document, "Boletim Epidemiológico de Eventos Adversos (IHI-GTT)");

            addClassIdentificationSection(document, academicClass, dashboard.getPedagogicalMetrics(), gtt);
            addGttIndicatorsSection(document, gtt);
            addHarmDistributionSection(document, gtt);
            addModuleDistributionSection(document, modDist);
            addTopTriggersSection(document, topTriggers);
            if (concordanceSummary.evaluatedAudits > 0) {
                addDiagnosticConcordanceSection(document, concordanceSummary);
            }

            layout.addInstitutionalFooter(document);

            document.close();
            return out.toByteArray();
        } catch (Exception e) {
            log.error("Erro na geração do boletim epidemiológico em PDF", e);
            throw new BusinessException("Falha ao gerar boletim epidemiológico em PDF: " + e.getMessage());
        }
    }

    private Map<String, Long> initializeModuleDistribution() {
        Map<String, Long> modDist = new HashMap<>();
        modDist.put("C", 0L);
        modDist.put("M", 0L);
        modDist.put("S", 0L);
        modDist.put("I", 0L);
        modDist.put("P", 0L);
        modDist.put("E", 0L);
        return modDist;
    }

    private void addClassIdentificationSection(
            Document document,
            AcademicClass academicClass,
            PedagogicalMetricsDTO ped,
            GttMetricsDTO gtt
    ) throws DocumentException {
        layout.addSectionTitle(document, "1. IDENTIFICAÇÃO DA TURMA ACADÊMICA");
        PdfPTable classTable = new PdfPTable(4);
        classTable.setWidthPercentage(100);
        classTable.setWidths(new float[]{25, 25, 25, 25});
        classTable.setSpacingAfter(8f);

        int enrolled = ped.getTotalEnrolledStudents() != null ? ped.getTotalEnrolledStudents() : 0;
        int totalActivities = ped.getTotalActivities() != null ? ped.getTotalActivities() : 0;
        int totalSubmissions = ped.getTotalSubmissions() != null ? ped.getTotalSubmissions() : 0;
        int expected = enrolled * totalActivities;
        double submissionRate = expected > 0 ? (totalSubmissions * 100.0) / expected : 0.0;

        layout.addKeyValuePair(classTable, "Turma Acadêmica:", academicClass.getFormattedName(), 2);
        layout.addKeyValuePair(classTable, "Semestre Letivo:", academicClass.getAcademicPeriod(), 2);
        layout.addKeyValuePair(classTable, "Docente Responsável:", academicClass.getProfessor().getFullName(), 2);
        layout.addKeyValuePair(classTable, "Status da Turma:",
                Boolean.TRUE.equals(academicClass.getIsClosed()) ? "Encerrada" : "Ativa", 2);
        layout.addKeyValuePair(classTable, "Total de Alunos Matriculados:", String.valueOf(enrolled), 2);
        layout.addKeyValuePair(classTable, "Total de Atividades Práticas:", String.valueOf(totalActivities), 2);
        layout.addKeyValuePair(classTable, "Prontuários Auditados (Submissões):",
                String.valueOf(gtt.getTotalAdmissions()), 2);
        layout.addKeyValuePair(classTable, "Taxa de Entrega de Atividades:",
                String.format(PdfLayoutHelper.LOCALE_PT_BR, "%.1f%%", submissionRate), 2);
        document.add(classTable);
    }

    private void addGttIndicatorsSection(Document document, GttMetricsDTO gtt) throws DocumentException {
        layout.addSectionTitle(document, "2. INDICADORES EPIDEMIOLÓGICOS OFICIAIS (IHI GLOBAL TRIGGER TOOL)");
        PdfPTable metricCards = new PdfPTable(3);
        metricCards.setWidthPercentage(100);
        metricCards.setWidths(new float[]{33.3f, 33.3f, 33.3f});
        metricCards.setSpacingAfter(8f);

        layout.addMetricCard(metricCards, "Eventos Adversos / 1.000 Dias",
                String.format(PdfLayoutHelper.LOCALE_PT_BR, "%.2f", gtt.getAdverseEventsPer1000PatientDays()),
                "Total Dias-Paciente: " + gtt.getTotalPatientDays());

        layout.addMetricCard(metricCards, "Eventos Adversos / 100 Admissões",
                String.format(PdfLayoutHelper.LOCALE_PT_BR, "%.2f", gtt.getAdverseEventsPer100Admissions()),
                "Total de EA com Dano: " + gtt.getTotalAdverseEvents());

        layout.addMetricCard(metricCards, "% Admissões com Dano Real",
                String.format(PdfLayoutHelper.LOCALE_PT_BR, "%.1f%%", gtt.getPercentAdmissionsWithAdverseEvents()),
                "Prontuários c/ Dano: " + gtt.getAdmissionsWithAdverseEvents() + " de " + gtt.getTotalAdmissions());

        document.add(metricCards);
    }

    private void addHarmDistributionSection(Document document, GttMetricsDTO gtt) throws DocumentException {
        layout.addSectionTitle(document, "3. DISTRIBUIÇÃO DE GRAVIDADE DE DANO (NCC MERP CATEGORIAS E A I)");
        PdfPTable harmTable = new PdfPTable(4);
        harmTable.setWidthPercentage(100);
        harmTable.setWidths(new float[]{15, 50, 15, 20});
        harmTable.setSpacingAfter(8f);

        layout.addTableHeaderCell(harmTable, "Categoria");
        layout.addTableHeaderCell(harmTable, "Classificação Clínica do Dano");
        layout.addTableHeaderCell(harmTable, "Ocorrências");
        layout.addTableHeaderCell(harmTable, "% do Total de EA");

        Map<String, Long> harmDist = gtt.getHarmDistribution();
        long totalEa = gtt.getTotalAdverseEvents() > 0 ? gtt.getTotalAdverseEvents() : 1;

        addHarmRow(harmTable, "E", "Dano temporário com necessidade de intervenção", harmDist.getOrDefault("E", 0L), totalEa);
        addHarmRow(harmTable, "F", "Dano temporário com prolongamento do tempo de internação", harmDist.getOrDefault("F", 0L), totalEa);
        addHarmRow(harmTable, "G", "Dano permanente ao paciente", harmDist.getOrDefault("G", 0L), totalEa);
        addHarmRow(harmTable, "H", "Intervenção necessária para manter a vida (suporte vital)", harmDist.getOrDefault("H", 0L), totalEa);
        addHarmRow(harmTable, "I", "Óbito do paciente relacionado ao evento adverso", harmDist.getOrDefault("I", 0L), totalEa);
        document.add(harmTable);
    }

    private void addModuleDistributionSection(Document document, Map<String, Long> modDist) throws DocumentException {
        layout.addSectionTitle(document, "4. DISTRIBUIÇÃO DE GATILHOS POR MÓDULO IHI-GTT");
        PdfPTable modTable = new PdfPTable(3);
        modTable.setWidthPercentage(100);
        modTable.setWidths(new float[]{20, 55, 25});
        modTable.setSpacingAfter(8f);

        layout.addTableHeaderCell(modTable, "Código Módulo");
        layout.addTableHeaderCell(modTable, "Módulo Clínico Padronizado");
        layout.addTableHeaderCell(modTable, "Gatilhos Identificados");

        addModuleRow(modTable, "C", "Cuidados Gerais (Care)", modDist.getOrDefault("C", 0L));
        addModuleRow(modTable, "M", "Medicamentos (Medication)", modDist.getOrDefault("M", 0L));
        addModuleRow(modTable, "S", "Cirúrgico (Surgical)", modDist.getOrDefault("S", 0L));
        addModuleRow(modTable, "I", "Terapia Intensiva (Intensive Care)", modDist.getOrDefault("I", 0L));
        addModuleRow(modTable, "P", "Perinatal", modDist.getOrDefault("P", 0L));
        addModuleRow(modTable, "E", "Pronto-Socorro / Emergência", modDist.getOrDefault("E", 0L));
        document.add(modTable);
    }

    private void addTopTriggersSection(Document document, List<TriggerOccurrence> topTriggers) throws DocumentException {
        layout.addSectionTitle(document, "5. RANKING DOS GATILHOS CLÍNICOS MAIS PREVALENTES");
        if (topTriggers.isEmpty()) {
            layout.addEmptyMessage(document, "Nenhum gatilho clínico registrado na base de dados da turma.");
            return;
        }

        PdfPTable topTable = new PdfPTable(4);
        topTable.setWidthPercentage(100);
        topTable.setWidths(new float[]{15, 12, 55, 18});
        topTable.setSpacingAfter(10f);

        layout.addTableHeaderCell(topTable, "Gatilho");
        layout.addTableHeaderCell(topTable, "Módulo");
        layout.addTableHeaderCell(topTable, "Descrição do Gatilho");
        layout.addTableHeaderCell(topTable, "Detecções");

        for (TriggerOccurrence t : topTriggers) {
            layout.addTableCell(topTable, t.code, Element.ALIGN_CENTER);
            layout.addTableCell(topTable, t.module != null ? t.module : "—", Element.ALIGN_CENTER);
            layout.addTableCell(topTable, t.name != null ? t.name : "—", Element.ALIGN_LEFT);
            layout.addTableCell(topTable, String.valueOf(t.count), Element.ALIGN_CENTER, PdfLayoutHelper.FONT_CELL_PRIMARY);
        }
        document.add(topTable);
    }

    private void addDiagnosticConcordanceSection(Document document, ConcordanceSummary summary) throws DocumentException {
        layout.addSectionTitle(document, "6. CONCORDÂNCIA DIAGNÓSTICA FRENTE AO PADRÃO-OURO (IHI-GTT)");

        PdfPTable metricCards = new PdfPTable(4);
        metricCards.setWidthPercentage(100);
        metricCards.setWidths(new float[]{25f, 25f, 25f, 25f});
        metricCards.setSpacingAfter(8f);

        layout.addMetricCard(metricCards, "Precisão Média",
                String.format(PdfLayoutHelper.LOCALE_PT_BR, "%.2f%%", summary.averagePrecision()),
                "VP / (VP + FP)");

        layout.addMetricCard(metricCards, "Sensibilidade Média",
                String.format(PdfLayoutHelper.LOCALE_PT_BR, "%.2f%%", summary.averageRecall()),
                "VP / (VP + FN)");

        layout.addMetricCard(metricCards, "F1-Score Médio",
                String.format(PdfLayoutHelper.LOCALE_PT_BR, "%.2f%%", summary.averageF1Score()),
                "Média harmônica P/S");

        layout.addMetricCard(metricCards, "Concordância NCC MERP",
                String.format(PdfLayoutHelper.LOCALE_PT_BR, "%.2f%%", summary.averageSeverityConcordance()),
                "Gravidade nos VP");

        document.add(metricCards);

        PdfPTable totalsTable = new PdfPTable(4);
        totalsTable.setWidthPercentage(100);
        totalsTable.setWidths(new float[]{25f, 25f, 25f, 25f});
        totalsTable.setSpacingAfter(10f);

        layout.addTableHeaderCell(totalsTable, "Auditorias Avaliadas");
        layout.addTableHeaderCell(totalsTable, "Verdadeiros Positivos (VP)");
        layout.addTableHeaderCell(totalsTable, "Falsos Positivos (FP)");
        layout.addTableHeaderCell(totalsTable, "Falsos Negativos (FN)");

        layout.addTableCell(totalsTable, String.valueOf(summary.evaluatedAudits),
                Element.ALIGN_CENTER, PdfLayoutHelper.FONT_CELL_PRIMARY);
        layout.addTableCell(totalsTable, String.valueOf(summary.totalTruePositives),
                Element.ALIGN_CENTER, PdfLayoutHelper.FONT_CELL_SUCCESS);
        layout.addTableCell(totalsTable, String.valueOf(summary.totalFalsePositives),
                Element.ALIGN_CENTER, PdfLayoutHelper.FONT_CELL_DANGER);
        layout.addTableCell(totalsTable, String.valueOf(summary.totalFalseNegatives),
                Element.ALIGN_CENTER, PdfLayoutHelper.FONT_CELL_DANGER);

        document.add(totalsTable);
    }

    private void addHarmRow(PdfPTable table, String category, String description, long count, long totalEa) {
        double pct = (count * 100.0) / totalEa;
        layout.addTableCell(table, "Categoria " + category, Element.ALIGN_CENTER, PdfLayoutHelper.FONT_CELL_DANGER);
        layout.addTableCell(table, description, Element.ALIGN_LEFT);
        layout.addTableCell(table, String.valueOf(count), Element.ALIGN_CENTER);
        layout.addTableCell(table, String.format(PdfLayoutHelper.LOCALE_PT_BR, "%.1f%%", pct), Element.ALIGN_CENTER);
    }

    private void addModuleRow(PdfPTable table, String code, String name, long count) {
        layout.addTableCell(table, "Módulo " + code, Element.ALIGN_CENTER, PdfLayoutHelper.FONT_CELL_PRIMARY);
        layout.addTableCell(table, name, Element.ALIGN_LEFT);
        layout.addTableCell(table, String.valueOf(count), Element.ALIGN_CENTER);
    }

    private static class ConcordanceSummary {
        int evaluatedAudits;
        int totalTruePositives;
        int totalFalsePositives;
        int totalFalseNegatives;
        double precisionSum;
        double recallSum;
        double f1ScoreSum;
        double severityConcordanceSum;

        void add(DiagnosticConcordanceDTO concordance) {
            evaluatedAudits++;
            totalTruePositives += concordance.getTruePositiveCount();
            totalFalsePositives += concordance.getFalsePositiveCount();
            totalFalseNegatives += concordance.getFalseNegativeCount();
            precisionSum += concordance.getPrecisionPercent();
            recallSum += concordance.getRecallPercent();
            f1ScoreSum += concordance.getF1ScorePercent();
            severityConcordanceSum += concordance.getSeverityConcordancePercent();
        }

        double averagePrecision() {
            return precisionSum / evaluatedAudits;
        }

        double averageRecall() {
            return recallSum / evaluatedAudits;
        }

        double averageF1Score() {
            return f1ScoreSum / evaluatedAudits;
        }

        double averageSeverityConcordance() {
            return severityConcordanceSum / evaluatedAudits;
        }
    }

    private static class TriggerOccurrence {
        final String code;
        final String name;
        final String module;
        int count;

        TriggerOccurrence(String code, String name, String module, int count) {
            this.code = code;
            this.name = name;
            this.module = module;
            this.count = count;
        }
    }
}
