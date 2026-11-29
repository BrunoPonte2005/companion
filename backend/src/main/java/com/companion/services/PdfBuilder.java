package com.companion.services;

import org.openpdf.text.Chunk;
import org.openpdf.text.Document;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.Rectangle;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Gera o PDF de uma exportação da administração: página A4 deitada, título,
 * data de geração e uma tabela com cabeçalho repetido em cada página.
 * Textos muito longos (ex.: conteúdo denunciado) são cortados para a tabela
 * continuar legível; o CSV traz o texto completo.
 */
public final class PdfBuilder {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    // O servidor (Railway) roda em UTC; a data de geração sai no horário de Fortaleza.
    private static final ZoneId BRAZIL = ZoneId.of("America/Fortaleza");
    private static final int MAX_CELL_LENGTH = 160;
    private static final Color BRAND = new Color(0xFF, 0x85, 0x00);
    private static final Color STRIPE = new Color(0xFB, 0xF4, 0xEC);

    private static final Font TITLE = new Font(Font.HELVETICA, 16, Font.BOLD);
    private static final Font SUBTITLE = new Font(Font.HELVETICA, 9, Font.NORMAL, Color.DARK_GRAY);
    private static final Font HEADER = new Font(Font.HELVETICA, 7.5f, Font.BOLD, Color.WHITE);
    private static final Font CELL = new Font(Font.HELVETICA, 7.5f, Font.NORMAL);

    private PdfBuilder() { }

    static byte[] render(ExportTable table, String subtitle) {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4.rotate(), 28, 28, 28, 28);
        PdfWriter.getInstance(document, output);
        document.addTitle(table.title());
        document.addCreator("Companion");
        document.open();

        document.add(new Paragraph(table.title(), TITLE));
        String generated = "Gerado em " + DATE_TIME.format(LocalDateTime.now(BRAZIL))
                + " · " + table.rows().size() + (table.rows().size() == 1 ? " registro" : " registros")
                + (subtitle == null || subtitle.isBlank() ? "" : " · " + subtitle);
        Paragraph info = new Paragraph(generated, SUBTITLE);
        info.setSpacingAfter(10);
        document.add(info);

        if (table.rows().isEmpty()) {
            document.add(new Paragraph(new Chunk("Nenhum registro para exportar.", CELL)));
        } else {
            document.add(buildTable(table));
        }
        document.close();
        return output.toByteArray();
    }

    private static PdfPTable buildTable(ExportTable table) {
        float[] widths = new float[table.columns().size()];
        for (int i = 0; i < widths.length; i++) widths[i] = table.columns().get(i).width();

        PdfPTable pdfTable = new PdfPTable(widths);
        pdfTable.setWidthPercentage(100);
        pdfTable.setHeaderRows(1);

        for (ExportTable.Column column : table.columns()) {
            PdfPCell cell = cell(column.label(), HEADER);
            cell.setBackgroundColor(BRAND);
            pdfTable.addCell(cell);
        }
        for (int r = 0; r < table.rows().size(); r++) {
            for (Object value : table.rows().get(r)) {
                PdfPCell cell = cell(format(value), CELL);
                if (r % 2 == 1) cell.setBackgroundColor(STRIPE);
                pdfTable.addCell(cell);
            }
        }
        return pdfTable;
    }

    private static PdfPCell cell(String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setPadding(4);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setBorder(Rectangle.BOTTOM);
        cell.setBorderColor(new Color(0xE5, 0xDD, 0xD3));
        return cell;
    }

    static String format(Object value) {
        if (value == null) return "—";
        if (value instanceof LocalDateTime dateTime) return DATE_TIME.format(dateTime);
        String text = value.toString().replaceAll("\\s+", " ").strip();
        return text.length() > MAX_CELL_LENGTH ? text.substring(0, MAX_CELL_LENGTH - 1) + "…" : text;
    }
}
