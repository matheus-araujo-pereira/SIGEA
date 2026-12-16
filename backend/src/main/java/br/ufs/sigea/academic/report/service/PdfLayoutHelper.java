package br.ufs.sigea.academic.report.service;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Componente utilitário compartilhado para layout, paleta clínica e constantes de tipografia
 * OpenPDF utilizadas nos relatórios oficiais do SIGEA.
 */
@Component
public class PdfLayoutHelper {

    public static final Locale LOCALE_PT_BR = Locale.of("pt", "BR");

    public static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter
            .ofPattern("dd/MM/yyyy HH:mm")
            .withZone(ZoneId.of("America/Maceio"))
            .withLocale(LOCALE_PT_BR);

    // Cores do Design System SIGEA (Semiótica Clínica)
    public static final Color COLOR_PRIMARY = new Color(30, 58, 138);       // #1E3A8A (Azul Clínico Profundo)
    public static final Color COLOR_SUCCESS = new Color(5, 150, 105);       // #059669 (Verde Esmeralda Cirúrgico)
    public static final Color COLOR_DANGER = new Color(220, 38, 38);        // #DC2626 (Carmim de Alto Risco)
    public static final Color COLOR_BG_HEADER = new Color(241, 245, 249);   // #F1F5F9 (Cinza Cabeçalho)
    public static final Color COLOR_BG_ALT = new Color(248, 250, 252);      // #F8FAFC (Cinza Claro)
    public static final Color COLOR_TEXT_DARK = new Color(15, 23, 42);      // #0F172A (Texto Principal)
    public static final Color COLOR_TEXT_MUTED = new Color(100, 116, 139);  // #64748B (Texto Secundário)
    public static final Color COLOR_BORDER = new Color(226, 232, 240);      // #E2E8F0 (Borda Suave)

    // Constantes reutilizáveis de tipografia OpenPDF (evita instanciação de FontFactory em loops)
    public static final Font FONT_HEADER_TITLE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, Color.WHITE);
    public static final Font FONT_HEADER_SUB = FontFactory.getFont(FontFactory.HELVETICA, 8, new Color(224, 231, 255));
    public static final Font FONT_DOC_TITLE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13, new Color(254, 240, 138));
    public static final Font FONT_LEGAL = FontFactory.getFont(FontFactory.HELVETICA, 7, new Color(203, 213, 225));

    public static final Font FONT_SECTION = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, COLOR_PRIMARY);
    public static final Font FONT_LABEL = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, COLOR_TEXT_DARK);
    public static final Font FONT_VALUE = FontFactory.getFont(FontFactory.HELVETICA, 8, COLOR_TEXT_DARK);
    public static final Font FONT_TABLE_HEADER = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, COLOR_PRIMARY);
    public static final Font FONT_FOOTER = FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 7, COLOR_TEXT_MUTED);

    public static final Font FONT_CELL_DEFAULT = FontFactory.getFont(FontFactory.HELVETICA, 7.5f, COLOR_TEXT_DARK);
    public static final Font FONT_CELL_PRIMARY = FontFactory.getFont(FontFactory.HELVETICA, 7.5f, COLOR_PRIMARY);
    public static final Font FONT_CELL_DANGER = FontFactory.getFont(FontFactory.HELVETICA, 7.5f, COLOR_DANGER);
    public static final Font FONT_CELL_SUCCESS = FontFactory.getFont(FontFactory.HELVETICA, 7.5f, COLOR_SUCCESS);

    public static final Font FONT_CARD_LABEL = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7.5f, COLOR_PRIMARY);
    public static final Font FONT_CARD_VALUE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 15f, COLOR_PRIMARY);
    public static final Font FONT_CARD_SUBTEXT = FontFactory.getFont(FontFactory.HELVETICA, 7f, COLOR_TEXT_MUTED);

    /**
     * Adiciona o cabeçalho institucional padrão da UFS/SIGEA ao documento PDF.
     *
     * @param document      Documento OpenPDF aberto
     * @param documentTitle Título específico do relatório
     * @throws DocumentException Em caso de erro ao inserir elementos no PDF
     */
    public void addInstitutionalHeader(Document document, String documentTitle) throws DocumentException {
        PdfPTable headerTable = new PdfPTable(1);
        headerTable.setWidthPercentage(100);
        headerTable.setSpacingAfter(8f);

        PdfPCell titleCell = new PdfPCell();
        titleCell.setBackgroundColor(COLOR_PRIMARY);
        titleCell.setPadding(8f);
        titleCell.setBorder(PdfPCell.NO_BORDER);

        Paragraph inst = new Paragraph("UNIVERSIDADE FEDERAL DE SERGIPE — UFS", FONT_HEADER_TITLE);
        inst.setAlignment(Element.ALIGN_CENTER);
        titleCell.addElement(inst);

        Paragraph dept = new Paragraph("DCOMP • DEN (Departamento de Enfermagem) • SIGEA", FONT_HEADER_SUB);
        dept.setAlignment(Element.ALIGN_CENTER);
        titleCell.addElement(dept);

        Paragraph mainTitle = new Paragraph(documentTitle.toUpperCase(), FONT_DOC_TITLE);
        mainTitle.setAlignment(Element.ALIGN_CENTER);
        mainTitle.setSpacingBefore(3f);
        titleCell.addElement(mainTitle);

        Paragraph legal = new Paragraph(
                "Comitê de Ética em Pesquisa (CEP/UFS) — CAAE nº 91836925.8.0000.5546 | Metodologia IHI-GTT",
                FONT_LEGAL);
        legal.setAlignment(Element.ALIGN_CENTER);
        titleCell.addElement(legal);

        headerTable.addCell(titleCell);
        document.add(headerTable);
    }

    /**
     * Adiciona um título de seção principal ao documento PDF.
     *
     * @param document Documento OpenPDF aberto
     * @param title    Título da seção
     * @throws DocumentException Em caso de erro ao inserir elementos no PDF
     */
    public void addSectionTitle(Document document, String title) throws DocumentException {
        Paragraph p = new Paragraph(title, FONT_SECTION);
        p.setSpacingBefore(4f);
        p.setSpacingAfter(3f);
        document.add(p);
    }

    /**
     * Adiciona um subtítulo de subseção (ex.: ferramenta da qualidade individual).
     *
     * @param document Documento OpenPDF aberto
     * @param title    Título da subseção
     * @throws DocumentException Em caso de erro ao inserir elementos no PDF
     */
    public void addSubSectionTitle(Document document, String title) throws DocumentException {
        Paragraph p = new Paragraph(title, FONT_LABEL);
        p.setSpacingBefore(4f);
        p.setSpacingAfter(2f);
        document.add(p);
    }

    /**
     * Adiciona um parágrafo informativo para seções sem dados preenchidos.
     *
     * @param document Documento OpenPDF aberto
     * @param message  Texto descritivo de ausência de registros
     * @throws DocumentException Em caso de erro ao inserir elementos no PDF
     */
    public void addEmptyMessage(Document document, String message) throws DocumentException {
        Paragraph p = new Paragraph(message, FONT_VALUE);
        p.setSpacingAfter(8f);
        document.add(p);
    }

    /**
     * Adiciona uma célula formatada de par chave-valor em uma tabela de metadados.
     *
     * @param table   Tabela alvo
     * @param label   Rótulo em negrito
     * @param value   Valor textual (exibe "—" quando nulo)
     * @param colSpan Quantidade de colunas ocupadas pela célula
     */
    public void addKeyValuePair(PdfPTable table, String label, String value, int colSpan) {
        PdfPCell cell = new PdfPCell();
        cell.setColspan(colSpan);
        cell.setPadding(3.5f);
        cell.setBorderColor(COLOR_BORDER);
        cell.setBackgroundColor(COLOR_BG_ALT);

        Paragraph p = new Paragraph();
        p.add(new Phrase(label + " ", FONT_LABEL));
        p.add(new Phrase(value != null ? value : "—", FONT_VALUE));
        cell.addElement(p);
        table.addCell(cell);
    }

    /**
     * Adiciona uma célula de cabeçalho padronizada a uma tabela PDF.
     *
     * @param table Tabela alvo
     * @param text  Texto do cabeçalho
     */
    public void addTableHeaderCell(PdfPTable table, String text) {
        PdfPCell cell = new PdfPCell(new Phrase(text, FONT_TABLE_HEADER));
        cell.setBackgroundColor(COLOR_BG_HEADER);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setPadding(4f);
        cell.setBorderColor(COLOR_BORDER);
        table.addCell(cell);
    }

    /**
     * Adiciona uma célula de dados padrão utilizando a constante {@link #FONT_CELL_DEFAULT}.
     *
     * @param table Tabela alvo
     * @param text  Texto da célula (exibe "—" quando nulo)
     * @param align Alinhamento horizontal OpenPDF
     */
    public void addTableCell(PdfPTable table, String text, int align) {
        addTableCell(table, text, align, FONT_CELL_DEFAULT);
    }

    /**
     * Adiciona uma célula de dados com constante de fonte OpenPDF pré-instanciada.
     *
     * @param table Tabela alvo
     * @param text  Texto da célula (exibe "—" quando nulo)
     * @param align Alinhamento horizontal OpenPDF
     * @param font  Constante de fonte OpenPDF reutilizável
     */
    public void addTableCell(PdfPTable table, String text, int align, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text != null ? text : "—", font));
        cell.setHorizontalAlignment(align);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setPadding(3.5f);
        cell.setBorderColor(COLOR_BORDER);
        table.addCell(cell);
    }

    /**
     * Adiciona um cartão de indicador epidemiológico em destaque no boletim da turma.
     *
     * @param table   Tabela de cartões
     * @param label   Título do indicador
     * @param value   Valor principal formatado
     * @param subtext Texto complementar de contexto
     */
    public void addMetricCard(PdfPTable table, String label, String value, String subtext) {
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(COLOR_BG_HEADER);
        cell.setBorderColor(COLOR_PRIMARY);
        cell.setBorderWidth(1.5f);
        cell.setPadding(6f);

        Paragraph pLabel = new Paragraph(label, FONT_CARD_LABEL);
        pLabel.setAlignment(Element.ALIGN_CENTER);
        cell.addElement(pLabel);

        Paragraph pVal = new Paragraph(value, FONT_CARD_VALUE);
        pVal.setAlignment(Element.ALIGN_CENTER);
        pVal.setSpacingBefore(2f);
        pVal.setSpacingAfter(2f);
        cell.addElement(pVal);

        Paragraph pSub = new Paragraph(subtext, FONT_CARD_SUBTEXT);
        pSub.setAlignment(Element.ALIGN_CENTER);
        cell.addElement(pSub);

        table.addCell(cell);
    }

    /**
     * Adiciona o rodapé institucional com data e hora de emissão no fuso de Aracaju/Maceió.
     *
     * @param document Documento OpenPDF aberto
     * @throws DocumentException Em caso de erro ao inserir elementos no PDF
     */
    public void addInstitutionalFooter(Document document) throws DocumentException {
        Paragraph footer = new Paragraph(
                "SIGEA: Sistema Inteligente de Gestão de Eventos Adversos — Emissão gerada em " +
                        formatInstant(Instant.now()) + " • Documento de uso acadêmico e pesquisa clínica.",
                FONT_FOOTER);
        footer.setAlignment(Element.ALIGN_CENTER);
        footer.setSpacingBefore(10f);
        document.add(footer);
    }

    /**
     * Formata um {@link Instant} no padrão brasileiro {@code dd/MM/yyyy HH:mm}.
     *
     * @param instant Instante temporal (pode ser nulo)
     * @return Data/hora formatada ou {@code "—"} quando nulo
     */
    public String formatInstant(Instant instant) {
        if (instant == null) {
            return "—";
        }
        return DATE_TIME_FORMATTER.format(instant);
    }
}
