package com.companion.services;

import java.util.List;

/**
 * Os dados de uma exportação, montados uma vez só e depois gravados em CSV
 * ({@link CsvBuilder}) ou PDF ({@link PdfBuilder}).
 *
 * @param title   título do relatório (usado no PDF)
 * @param columns colunas, com o nome técnico (cabeçalho do CSV) e o rótulo (cabeçalho do PDF)
 * @param rows    uma lista de células por linha, na ordem das colunas
 */
public record ExportTable(String title, List<Column> columns, List<List<Object>> rows) {

    /**
     * @param id    nome no cabeçalho do CSV (ex.: "email_verificado")
     * @param label nome no cabeçalho do PDF (ex.: "E-mail verificado")
     * @param width largura relativa da coluna no PDF
     */
    public record Column(String id, String label, float width) { }

    public byte[] toCsv() {
        CsvBuilder csv = new CsvBuilder().row(columns.stream().map(Column::id).toArray());
        rows.forEach(row -> csv.row(row.toArray()));
        return csv.toBytes();
    }

    public byte[] toPdf(String subtitle) {
        return PdfBuilder.render(this, subtitle);
    }
}
