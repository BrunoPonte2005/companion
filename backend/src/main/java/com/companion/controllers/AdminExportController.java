package com.companion.controllers;

import com.companion.aspects.Audited;
import com.companion.enums.ReportStatus;
import com.companion.services.ExportService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/** Exportação em CSV e PDF para a administração (acesso só de ADMIN, via SecurityConfig). */
@RestController
@RequestMapping("/api/admin/export")
public class AdminExportController {

    private static final MediaType CSV = MediaType.parseMediaType("text/csv;charset=UTF-8");

    private final ExportService exportService;

    public AdminExportController(ExportService exportService) {
        this.exportService = exportService;
    }

    @Audited(action = "EXPORTAR_USUARIOS_CSV")
    @GetMapping("/users.csv")
    public ResponseEntity<byte[]> users() {
        return file("usuarios", "csv", CSV, exportService.exportUsersCsv());
    }

    @Audited(action = "EXPORTAR_USUARIOS_PDF")
    @GetMapping("/users.pdf")
    public ResponseEntity<byte[]> usersPdf() {
        return file("usuarios", "pdf", MediaType.APPLICATION_PDF, exportService.exportUsersPdf());
    }

    @Audited(action = "EXPORTAR_DENUNCIAS_CSV")
    @GetMapping("/reports.csv")
    public ResponseEntity<byte[]> reports(@RequestParam(required = false) ReportStatus status) {
        return file("denuncias", "csv", CSV, exportService.exportReportsCsv(status));
    }

    @Audited(action = "EXPORTAR_DENUNCIAS_PDF")
    @GetMapping("/reports.pdf")
    public ResponseEntity<byte[]> reportsPdf(@RequestParam(required = false) ReportStatus status) {
        return file("denuncias", "pdf", MediaType.APPLICATION_PDF, exportService.exportReportsPdf(status));
    }

    private ResponseEntity<byte[]> file(String name, String extension, MediaType type, byte[] content) {
        String filename = name + "-" + LocalDate.now() + "." + extension;
        return ResponseEntity.ok()
                .contentType(type)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(filename).build().toString())
                .body(content);
    }
}
