package br.ufs.sigea.academic.report.service;

import br.ufs.sigea.academic.activity.domain.ActivitySubmission;
import br.ufs.sigea.academic.activity.domain.data.FiveWTwoHItemData;
import br.ufs.sigea.academic.activity.domain.data.GutItemData;
import br.ufs.sigea.academic.activity.domain.data.IdentifiedTriggerData;
import br.ufs.sigea.academic.activity.domain.data.IshikawaData;
import br.ufs.sigea.academic.activity.domain.data.PdcaData;
import br.ufs.sigea.academic.activity.domain.data.QualityToolsData;
import br.ufs.sigea.academic.activity.domain.data.SwotData;
import br.ufs.sigea.common.exception.BusinessException;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.stream.Stream;

/**
 * Construtor especializado para geração do Relatório Individual de Auditoria Clínica em PDF,
 * contemplando identificação, gatilhos IHI-GTT, todas as 6 Ferramentas da Qualidade
 * (Ishikawa, GUT, 5W2H, PDCA/PDSA, Matriz SWOT e Brainstorming) e parecer docente.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class SubmissionPdfBuilder {

    private final PdfLayoutHelper layout;

    /**
     * Constrói o PDF individual da auditoria clínica de uma submissão discente.
     *
     * @param submission Submissão carregada com detalhes de atividade, turma e discente
     * @return Array de bytes do documento PDF gerado
     * @throws BusinessException Em caso de falha interna na montagem do PDF
     */
    public byte[] build(ActivitySubmission submission) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 32, 32, 32, 32);
            PdfWriter.getInstance(document, out);
            document.open();

            layout.addInstitutionalHeader(document, "Relatório Oficial de Auditoria Clínica (IHI-GTT)");

            addIdentificationSection(document, submission);
            addTriggersSection(document, submission);
            addQualityToolsSection(document, submission.getQualityToolsData());
            addEvaluationSection(document, submission);

            layout.addInstitutionalFooter(document);

            document.close();
            return out.toByteArray();
        } catch (Exception e) {
            log.error("Erro na geração do relatório de auditoria clínica em PDF", e);
            throw new BusinessException("Falha ao gerar relatório de auditoria em PDF: " + e.getMessage());
        }
    }

    private void addIdentificationSection(Document document, ActivitySubmission sub) throws DocumentException {
        layout.addSectionTitle(document, "1. IDENTIFICAÇÃO DA ATIVIDADE E PRONTUÁRIO SIMULADO");
        PdfPTable infoTable = new PdfPTable(4);
        infoTable.setWidthPercentage(100);
        infoTable.setWidths(new float[]{25, 25, 25, 25});
        infoTable.setSpacingAfter(8f);

        layout.addKeyValuePair(infoTable, "Atividade:", sub.getActivity().getTitle(), 4);
        layout.addKeyValuePair(infoTable, "Turma:", sub.getActivity().getAcademicClass().getFormattedName(), 2);
        layout.addKeyValuePair(infoTable, "Docente Orientador:",
                sub.getActivity().getAcademicClass().getProfessor().getFullName(), 2);
        layout.addKeyValuePair(infoTable, "Discente Auditor:", sub.getStudent().getFullName(), 2);
        String reg = sub.getStudent().getRegistrationNumber() != null ? sub.getStudent().getRegistrationNumber() : "—";
        layout.addKeyValuePair(infoTable, "Matrícula / E-mail:", reg + " (" + sub.getStudent().getEmail() + ")", 2);
        layout.addKeyValuePair(infoTable, "Data da Submissão:", layout.formatInstant(sub.getSubmissionDate()), 2);
        layout.addKeyValuePair(infoTable, "Prazo da Atividade:", layout.formatInstant(sub.getActivity().getDeadline()), 2);

        var cc = sub.getActivity().getClinicalCaseData();
        if (cc != null) {
            layout.addKeyValuePair(infoTable, "Paciente Simulado:", cc.getPatientName(), 2);
            String bed = cc.getBed() != null ? cc.getBed() : "—";
            int pDays = cc.getPatientDays() != null ? cc.getPatientDays() : 1;
            layout.addKeyValuePair(infoTable, "Leito / Internação:", bed + " | " + pDays + " dias-paciente", 2);
            if (isNotBlank(cc.getAdmissionNotes())) {
                layout.addKeyValuePair(infoTable, "Notas de Admissão:", cc.getAdmissionNotes(), 4);
            }
        }
        document.add(infoTable);
    }

    private void addTriggersSection(Document document, ActivitySubmission sub) throws DocumentException {
        layout.addSectionTitle(document, "2. GATILHOS CLÍNICOS E CLASSIFICAÇÃO DE DANO (FASE 1 - REVISÃO PRIMÁRIA)");
        List<IdentifiedTriggerData> triggers = sub.getIdentifiedTriggers() != null ? sub.getIdentifiedTriggers() : List.of();
        if (triggers.isEmpty()) {
            layout.addEmptyMessage(document,
                    "Nenhum gatilho clínico positivo foi apontado pelo discente auditor nesta revisão.");
            return;
        }

        PdfPTable trigTable = new PdfPTable(6);
        trigTable.setWidthPercentage(100);
        trigTable.setWidths(new float[]{10, 8, 26, 12, 12, 32});
        trigTable.setSpacingAfter(8f);

        layout.addTableHeaderCell(trigTable, "Código");
        layout.addTableHeaderCell(trigTable, "Mód.");
        layout.addTableHeaderCell(trigTable, "Gatilho Clínico");
        layout.addTableHeaderCell(trigTable, "Dano Real?");
        layout.addTableHeaderCell(trigTable, "NCC MERP");
        layout.addTableHeaderCell(trigTable, "Justificativa / Nexo Causal");

        for (IdentifiedTriggerData t : triggers) {
            boolean isHarm = Boolean.TRUE.equals(t.getIsHarm());
            layout.addTableCell(trigTable, t.getTriggerCode(), Element.ALIGN_CENTER);
            layout.addTableCell(trigTable, t.getModuleCode(), Element.ALIGN_CENTER);
            layout.addTableCell(trigTable, t.getTriggerName(), Element.ALIGN_LEFT);
            layout.addTableCell(trigTable, isHarm ? "SIM (EA)" : "NÃO", Element.ALIGN_CENTER,
                    isHarm ? PdfLayoutHelper.FONT_CELL_DANGER : PdfLayoutHelper.FONT_CELL_SUCCESS);
            layout.addTableCell(trigTable,
                    t.getHarmSeverityLetter() != null ? "Cat. " + t.getHarmSeverityLetter() : null,
                    Element.ALIGN_CENTER);
            layout.addTableCell(trigTable, t.getClinicalJustification(), Element.ALIGN_LEFT);
        }
        document.add(trigTable);
    }

    private void addQualityToolsSection(Document document, QualityToolsData qt) throws DocumentException {
        layout.addSectionTitle(document, "3. FERRAMENTAS DA QUALIDADE & ANÁLISE CAUSAL");
        if (qt == null) {
            layout.addEmptyMessage(document, "Nenhuma ferramenta da qualidade foi preenchida nesta submissão.");
            return;
        }

        boolean hasAnyTool = false;

        if (hasIshikawaContent(qt.getIshikawa())) {
            addIshikawaSection(document, qt.getIshikawa());
            hasAnyTool = true;
        }
        if (hasItems(qt.getGutItems())) {
            addGutSection(document, qt.getGutItems());
            hasAnyTool = true;
        }
        if (hasItems(qt.getFiveWTwoHItems())) {
            addFiveWTwoHSection(document, qt.getFiveWTwoHItems());
            hasAnyTool = true;
        }
        if (hasPdcaContent(qt.getPdca())) {
            addPdcaSection(document, qt.getPdca());
            hasAnyTool = true;
        }
        if (hasSwotContent(qt.getSwot())) {
            addSwotSection(document, qt.getSwot());
            hasAnyTool = true;
        }
        List<String> validBrainstormingNotes = nonBlankItems(qt.getBrainstormingNotes());
        if (!validBrainstormingNotes.isEmpty()) {
            addBrainstormingSection(document, validBrainstormingNotes);
            hasAnyTool = true;
        }

        if (!hasAnyTool) {
            layout.addEmptyMessage(document, "Nenhuma ferramenta da qualidade foi preenchida nesta submissão.");
        }
    }

    private void addIshikawaSection(Document document, IshikawaData ishikawa) throws DocumentException {
        layout.addSubSectionTitle(document, "A. Diagrama de Causa e Efeito (Ishikawa 6M):");

        PdfPTable ishiTable = new PdfPTable(2);
        ishiTable.setWidthPercentage(100);
        ishiTable.setWidths(new float[]{30, 70});
        ishiTable.setSpacingAfter(6f);

        layout.addTableHeaderCell(ishiTable, "Dimensão 6M");
        layout.addTableHeaderCell(ishiTable, "Causas Identificadas");

        if (isNotBlank(ishikawa.getCentralProblem())) {
            layout.addTableCell(ishiTable, "Problema Central (Efeito)", Element.ALIGN_LEFT,
                    PdfLayoutHelper.FONT_CELL_DANGER);
            layout.addTableCell(ishiTable, ishikawa.getCentralProblem().trim(), Element.ALIGN_LEFT);
        }

        addIshikawaRow(ishiTable, "Método", ishikawa.getMethodCauses());
        addIshikawaRow(ishiTable, "Máquina / Equipamento", ishikawa.getMachineCauses());
        addIshikawaRow(ishiTable, "Medida", ishikawa.getMeasurementCauses());
        addIshikawaRow(ishiTable, "Meio Ambiente", ishikawa.getEnvironmentCauses());
        addIshikawaRow(ishiTable, "Mão de Obra", ishikawa.getManpowerCauses());
        addIshikawaRow(ishiTable, "Material", ishikawa.getMaterialCauses());
        document.add(ishiTable);
    }

    private void addGutSection(Document document, List<GutItemData> gutItems) throws DocumentException {
        layout.addSubSectionTitle(document, "B. Matriz de Priorização GUT (Gravidade, Urgência, Tendência):");

        PdfPTable gutTable = new PdfPTable(5);
        gutTable.setWidthPercentage(100);
        gutTable.setWidths(new float[]{46, 12, 12, 12, 18});
        gutTable.setSpacingAfter(6f);

        layout.addTableHeaderCell(gutTable, "Problema / Ocorrência");
        layout.addTableHeaderCell(gutTable, "G (1-5)");
        layout.addTableHeaderCell(gutTable, "U (1-5)");
        layout.addTableHeaderCell(gutTable, "T (1-5)");
        layout.addTableHeaderCell(gutTable, "Total (GxUxT)");

        for (GutItemData g : gutItems) {
            layout.addTableCell(gutTable, g.getProblem(), Element.ALIGN_LEFT);
            layout.addTableCell(gutTable, String.valueOf(g.getGravity()), Element.ALIGN_CENTER);
            layout.addTableCell(gutTable, String.valueOf(g.getUrgency()), Element.ALIGN_CENTER);
            layout.addTableCell(gutTable, String.valueOf(g.getTrend()), Element.ALIGN_CENTER);
            layout.addTableCell(gutTable, String.valueOf(g.getScore()), Element.ALIGN_CENTER,
                    PdfLayoutHelper.FONT_CELL_PRIMARY);
        }
        document.add(gutTable);
    }

    private void addFiveWTwoHSection(Document document, List<FiveWTwoHItemData> items) throws DocumentException {
        layout.addSubSectionTitle(document, "C. Plano de Ação 5W2H:");

        PdfPTable fwhTable = new PdfPTable(7);
        fwhTable.setWidthPercentage(100);
        fwhTable.setWidths(new float[]{18, 16, 14, 14, 12, 14, 12});
        fwhTable.setSpacingAfter(6f);

        layout.addTableHeaderCell(fwhTable, "O quê (What)");
        layout.addTableHeaderCell(fwhTable, "Por quê (Why)");
        layout.addTableHeaderCell(fwhTable, "Onde (Where)");
        layout.addTableHeaderCell(fwhTable, "Quem (Who)");
        layout.addTableHeaderCell(fwhTable, "Quando (When)");
        layout.addTableHeaderCell(fwhTable, "Como (How)");
        layout.addTableHeaderCell(fwhTable, "Custo (Cost)");

        for (FiveWTwoHItemData f : items) {
            layout.addTableCell(fwhTable, f.getWhat(), Element.ALIGN_LEFT);
            layout.addTableCell(fwhTable, f.getWhy(), Element.ALIGN_LEFT);
            layout.addTableCell(fwhTable, f.getWhere(), Element.ALIGN_LEFT);
            layout.addTableCell(fwhTable, f.getWho(), Element.ALIGN_LEFT);
            layout.addTableCell(fwhTable, f.getWhen(), Element.ALIGN_LEFT);
            layout.addTableCell(fwhTable, f.getHow(), Element.ALIGN_LEFT);
            layout.addTableCell(fwhTable, f.getHowMuch(), Element.ALIGN_LEFT);
        }
        document.add(fwhTable);
    }

    private void addPdcaSection(Document document, PdcaData pdca) throws DocumentException {
        layout.addSubSectionTitle(document, "D. Ciclo de Melhoria Contínua (PDCA / PDSA):");

        PdfPTable pdcaTable = new PdfPTable(2);
        pdcaTable.setWidthPercentage(100);
        pdcaTable.setWidths(new float[]{28, 72});
        pdcaTable.setSpacingAfter(6f);

        layout.addTableHeaderCell(pdcaTable, "Etapa");
        layout.addTableHeaderCell(pdcaTable, "Descrição da Ação");

        addPdcaRow(pdcaTable, "P — Planejar (Plan)", pdca.getPlan());
        addPdcaRow(pdcaTable, "D — Executar (Do)", pdca.getDoPhase());
        addPdcaRow(pdcaTable, "C/S — Checar / Estudar (Check / Study)", pdca.getCheckPhase());
        addPdcaRow(pdcaTable, "A — Agir / Padronizar (Act)", pdca.getActPhase());
        document.add(pdcaTable);
    }

    private void addSwotSection(Document document, SwotData swot) throws DocumentException {
        layout.addSubSectionTitle(document, "E. Matriz SWOT (FOFA — Forças, Fraquezas, Oportunidades e Ameaças):");

        PdfPTable swotTable = new PdfPTable(2);
        swotTable.setWidthPercentage(100);
        swotTable.setWidths(new float[]{28, 72});
        swotTable.setSpacingAfter(6f);

        layout.addTableHeaderCell(swotTable, "Quadrante SWOT");
        layout.addTableHeaderCell(swotTable, "Fatores Identificados");

        addSwotRow(swotTable, "Forças (Strengths)", swot.getStrengths(), PdfLayoutHelper.FONT_CELL_SUCCESS);
        addSwotRow(swotTable, "Fraquezas (Weaknesses)", swot.getWeaknesses(), PdfLayoutHelper.FONT_CELL_DANGER);
        addSwotRow(swotTable, "Oportunidades (Opportunities)", swot.getOpportunities(), PdfLayoutHelper.FONT_CELL_PRIMARY);
        addSwotRow(swotTable, "Ameaças (Threats)", swot.getThreats(), PdfLayoutHelper.FONT_CELL_DANGER);
        document.add(swotTable);
    }

    private void addBrainstormingSection(Document document, List<String> notes) throws DocumentException {
        layout.addSubSectionTitle(document, "F. Brainstorming (Chuva de Ideias):");

        PdfPTable brainTable = new PdfPTable(2);
        brainTable.setWidthPercentage(100);
        brainTable.setWidths(new float[]{10, 90});
        brainTable.setSpacingAfter(6f);

        layout.addTableHeaderCell(brainTable, "#");
        layout.addTableHeaderCell(brainTable, "Ideia / Contribuição");

        for (int i = 0; i < notes.size(); i++) {
            layout.addTableCell(brainTable, String.valueOf(i + 1), Element.ALIGN_CENTER, PdfLayoutHelper.FONT_CELL_PRIMARY);
            layout.addTableCell(brainTable, notes.get(i).trim(), Element.ALIGN_LEFT);
        }
        document.add(brainTable);
    }

    private void addEvaluationSection(Document document, ActivitySubmission sub) throws DocumentException {
        layout.addSectionTitle(document, "4. AVALIAÇÃO DOCENTE & CONSENSO PEDAGÓGICO (FASE 2)");
        PdfPTable evalTable = new PdfPTable(2);
        evalTable.setWidthPercentage(100);
        evalTable.setWidths(new float[]{30, 70});
        evalTable.setSpacingAfter(10f);

        String notaFormatada = sub.isGraded()
                ? String.format(PdfLayoutHelper.LOCALE_PT_BR, "%.2f / 10,00", sub.getGrade())
                : "Pendente de Avaliação pelo Docente";
        layout.addKeyValuePair(evalTable, "Nota da Resolução:", notaFormatada, 2);
        layout.addKeyValuePair(evalTable, "Data da Avaliação:",
                sub.getGradedAt() != null ? layout.formatInstant(sub.getGradedAt()) : "—", 2);
        layout.addKeyValuePair(evalTable, "Parecer Pedagógico:",
                isNotBlank(sub.getProfessorFeedback())
                        ? sub.getProfessorFeedback()
                        : "Nenhum parecer detalhado registrado pelo docente.",
                2);
        document.add(evalTable);
    }

    private void addIshikawaRow(PdfPTable table, String category, List<String> causes) {
        layout.addTableCell(table, category, Element.ALIGN_LEFT, PdfLayoutHelper.FONT_CELL_PRIMARY);
        List<String> validCauses = nonBlankItems(causes);
        String causesStr = validCauses.isEmpty() ? "Nenhuma causa apontada." : String.join("; ", validCauses);
        layout.addTableCell(table, causesStr, Element.ALIGN_LEFT);
    }

    private void addPdcaRow(PdfPTable table, String stage, String content) {
        layout.addTableCell(table, stage, Element.ALIGN_LEFT, PdfLayoutHelper.FONT_CELL_PRIMARY);
        String text = isNotBlank(content) ? content.trim() : "Não preenchido.";
        layout.addTableCell(table, text, Element.ALIGN_LEFT);
    }

    private void addSwotRow(PdfPTable table, String quadrant, List<String> items, Font labelFont) {
        layout.addTableCell(table, quadrant, Element.ALIGN_LEFT, labelFont);
        List<String> validItems = nonBlankItems(items);
        String text = validItems.isEmpty() ? "Nenhum fator apontado." : String.join("; ", validItems);
        layout.addTableCell(table, text, Element.ALIGN_LEFT);
    }

    private boolean hasIshikawaContent(IshikawaData ishi) {
        if (ishi == null) {
            return false;
        }
        int totalCauses = nonBlankItems(ishi.getMethodCauses()).size()
                + nonBlankItems(ishi.getMachineCauses()).size()
                + nonBlankItems(ishi.getMeasurementCauses()).size()
                + nonBlankItems(ishi.getEnvironmentCauses()).size()
                + nonBlankItems(ishi.getManpowerCauses()).size()
                + nonBlankItems(ishi.getMaterialCauses()).size();
        return isNotBlank(ishi.getCentralProblem()) || totalCauses > 0;
    }

    private boolean hasPdcaContent(PdcaData pdca) {
        if (pdca == null) {
            return false;
        }
        return Stream.of(pdca.getPlan(), pdca.getDoPhase(), pdca.getCheckPhase(), pdca.getActPhase())
                .anyMatch(this::isNotBlank);
    }

    private boolean hasSwotContent(SwotData swot) {
        if (swot == null) {
            return false;
        }
        return Stream.of(swot.getStrengths(), swot.getWeaknesses(), swot.getOpportunities(), swot.getThreats())
                .anyMatch(list -> !nonBlankItems(list).isEmpty());
    }

    private boolean hasItems(List<?> list) {
        return list != null && !list.isEmpty();
    }

    private List<String> nonBlankItems(List<String> items) {
        if (items == null) {
            return List.of();
        }
        return items.stream()
                .filter(this::isNotBlank)
                .map(String::trim)
                .toList();
    }

    private boolean isNotBlank(String value) {
        return value != null && !value.isBlank();
    }
}
