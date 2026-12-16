package br.ufs.sigea.academic.report.service;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.PageSize;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.PdfWriter;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class PdfLayoutHelperTest {

    private PdfLayoutHelper helper;

    @BeforeEach
    void setUp() {
        helper = new PdfLayoutHelper();
    }

    @Test
    @DisplayName("Deve formatar Instant corretamente ou retornar travessão quando nulo")
    void shouldFormatInstantAndHandleNull() {
        assertThat(helper.formatInstant(null)).isEqualTo("—");
        String formatted = helper.formatInstant(Instant.parse("2026-09-20T15:30:00Z"));
        assertThat(formatted).isEqualTo("20/09/2026 12:30");
    }

    @Test
    @DisplayName("Deve renderizar componentes reutilizáveis com constantes de fontes sem erros")
    void shouldRenderReusableLayoutComponents() throws Exception {
        assertThat((Object) PdfLayoutHelper.FONT_CELL_DEFAULT).isNotNull();
        assertThat((Object) PdfLayoutHelper.FONT_CELL_PRIMARY).isNotNull();
        assertThat((Object) PdfLayoutHelper.FONT_CELL_DANGER).isNotNull();
        assertThat((Object) PdfLayoutHelper.FONT_CELL_SUCCESS).isNotNull();
        assertThat((Object) PdfLayoutHelper.FONT_CARD_LABEL).isNotNull();
        assertThat((Object) PdfLayoutHelper.FONT_CARD_VALUE).isNotNull();
        assertThat((Object) PdfLayoutHelper.FONT_CARD_SUBTEXT).isNotNull();

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 32, 32, 32, 32);
            PdfWriter.getInstance(doc, out);
            doc.open();

            helper.addInstitutionalHeader(doc, "Teste Institucional");
            helper.addSectionTitle(doc, "1. SEÇÃO TESTE");
            helper.addSubSectionTitle(doc, "Subseção Teste");
            helper.addEmptyMessage(doc, "Nenhum registro.");

            PdfPTable table = new PdfPTable(2);
            helper.addTableHeaderCell(table, "Coluna A");
            helper.addTableHeaderCell(table, "Coluna B");
            helper.addKeyValuePair(table, "Chave:", "Valor", 1);
            helper.addKeyValuePair(table, "Nula:", null, 1);
            helper.addTableCell(table, "Dado", Element.ALIGN_LEFT);
            helper.addTableCell(table, null, Element.ALIGN_CENTER, PdfLayoutHelper.FONT_CELL_PRIMARY);
            doc.add(table);

            PdfPTable cards = new PdfPTable(1);
            helper.addMetricCard(cards, "Indicador", "12,50", "Contexto");
            doc.add(cards);

            helper.addInstitutionalFooter(doc);
            doc.close();

            byte[] pdf = out.toByteArray();
            assertThat(pdf).isNotEmpty();

            try (PdfReader reader = new PdfReader(pdf)) {
                String text = new PdfTextExtractor(reader).getTextFromPage(1);
                assertThat(text).contains("UNIVERSIDADE FEDERAL DE SERGIPE");
                assertThat(text).contains("TESTE INSTITUCIONAL");
                assertThat(text).contains("1. SEÇÃO TESTE");
                assertThat(text).contains("Indicador");
                assertThat(text).contains("12,50");
            }
        }
    }
}
