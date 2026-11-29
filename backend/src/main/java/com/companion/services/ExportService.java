package com.companion.services;

import com.companion.entities.Report;
import com.companion.entities.User;
import com.companion.enums.ReportStatus;
import com.companion.repositories.ReportRepository;
import com.companion.repositories.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Exportação de dados para a administração, em CSV ou PDF. Os dados são
 * montados uma vez ({@link ExportTable}) e só o formato muda. A permissão
 * (ADMIN) é exigida em SecurityConfig, pois os endpoints ficam sob /api/admin.
 * Nunca exporta senha nem dados de autenticação.
 */
@Service
public class ExportService {

    private static final List<ExportTable.Column> USER_COLUMNS = List.of(
            new ExportTable.Column("id", "ID", 0.5f),
            new ExportTable.Column("email", "E-mail", 2.6f),
            new ExportTable.Column("nome", "Nome", 2f),
            new ExportTable.Column("username", "Username", 1.4f),
            new ExportTable.Column("matricula", "Matrícula", 1.1f),
            new ExportTable.Column("curso", "Curso", 1.8f),
            new ExportTable.Column("semestre", "Semestre", 0.8f),
            new ExportTable.Column("perfil", "Perfil", 0.8f),
            new ExportTable.Column("situacao", "Situação", 1f),
            new ExportTable.Column("email_verificado", "E-mail verificado", 0.9f),
            new ExportTable.Column("criado_em", "Criado em", 1.2f));

    private static final List<ExportTable.Column> REPORT_COLUMNS = List.of(
            new ExportTable.Column("id", "ID", 0.5f),
            new ExportTable.Column("situacao", "Situação", 1f),
            new ExportTable.Column("motivo", "Motivo", 1.1f),
            new ExportTable.Column("tipo_alvo", "Tipo do alvo", 1.1f),
            new ExportTable.Column("id_alvo", "ID do alvo", 0.6f),
            new ExportTable.Column("id_duvida", "ID da dúvida", 0.7f),
            new ExportTable.Column("conteudo_denunciado", "Conteúdo denunciado", 3f),
            new ExportTable.Column("detalhes", "Detalhes", 2.2f),
            new ExportTable.Column("denunciante", "Denunciante", 1.2f),
            new ExportTable.Column("analisado_por", "Analisado por", 1.2f),
            new ExportTable.Column("criada_em", "Criada em", 1.1f),
            new ExportTable.Column("analisada_em", "Analisada em", 1.1f));

    private final UserRepository userRepository;
    private final ReportRepository reportRepository;

    public ExportService(UserRepository userRepository, ReportRepository reportRepository) {
        this.userRepository = userRepository;
        this.reportRepository = reportRepository;
    }

    @Transactional(readOnly = true)
    public byte[] exportUsersCsv() {
        return usersTable().toCsv();
    }

    @Transactional(readOnly = true)
    public byte[] exportUsersPdf() {
        return usersTable().toPdf(null);
    }

    /** Todas as denúncias, ou só as da situação informada. */
    @Transactional(readOnly = true)
    public byte[] exportReportsCsv(ReportStatus status) {
        return reportsTable(status).toCsv();
    }

    /** Todas as denúncias, ou só as da situação informada. */
    @Transactional(readOnly = true)
    public byte[] exportReportsPdf(ReportStatus status) {
        return reportsTable(status).toPdf(status == null ? "Todas as situações" : "Situação: " + status);
    }

    private ExportTable usersTable() {
        List<List<Object>> rows = new ArrayList<>();
        for (User user : userRepository.findAll(Sort.by("id"))) {
            rows.add(row(user.getId(), user.getEmail(), user.getName(), user.getUsername(),
                    user.getRegistrationNumber(),
                    user.getCourse() == null ? null : user.getCourse().getName(),
                    user.getSemester(), user.getRole(), user.getStatus(),
                    user.getEmailVerifiedAt() != null ? "sim" : "nao", user.getCreatedAt()));
        }
        return new ExportTable("Companion · Usuários", USER_COLUMNS, rows);
    }

    private ExportTable reportsTable(ReportStatus status) {
        List<Report> reports = status == null
                ? reportRepository.findAllForExport()
                : reportRepository.findAllForExportByStatus(status);
        List<List<Object>> rows = new ArrayList<>();
        for (Report report : reports) {
            boolean postTarget = report.getPost() != null;
            rows.add(row(report.getId(), report.getStatus(), report.getReason(),
                    postTarget ? "POST" : "POST_COMMENT",
                    postTarget ? report.getPost().getId() : report.getPostComment().getId(),
                    postTarget ? report.getPost().getId() : report.getPostComment().getPost().getId(),
                    postTarget ? report.getPost().getTitle() : report.getPostComment().getContent(),
                    report.getDetails(), label(report.getReporter()), label(report.getReviewedBy()),
                    report.getCreatedAt(), report.getReviewedAt()));
        }
        return new ExportTable("Companion · Denúncias", REPORT_COLUMNS, rows);
    }

    /** Arrays.asList aceita células nulas (List.of não aceita). */
    private static List<Object> row(Object... cells) {
        return Arrays.asList(cells);
    }

    private static String label(User user) {
        if (user == null) return null;
        return user.getUsername() != null ? user.getUsername() : user.getEmail();
    }
}
