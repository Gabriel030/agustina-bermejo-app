package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.dto.ProgramEnrollmentApplicationPage;
import com.red_escuela.backend.enrollment.dto.ProgramEnrollmentApplicationResponse;
import com.red_escuela.backend.shared.export.ExportPage;
import com.red_escuela.backend.shared.pagination.PageResponse;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
public class ProgramApplicationExportReader {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ProgramApplicationHistory history;
    private final ProgramApplicationReviewViews reviewViews;

    public ProgramApplicationExportReader(ProgramApplicationHistory history, ProgramApplicationReviewViews reviewViews) {
        this.history = history;
        this.reviewViews = reviewViews;
    }

    public static List<String> headers(boolean includePersonalData) {
        List<String> headers = new ArrayList<>(List.of("Solicitante", "Correo", "Carrera", "Cohorte", "Estado",
                "Fecha de solicitud", "Fecha de resolución", "Resuelta por", "Motivo de rechazo", "Documentación completa"));
        if (includePersonalData) {
            headers.add("DNI");
        }
        return headers;
    }

    public ExportPage readPending(int page, int size, boolean includePersonalData) {
        PageResponse<ProgramEnrollmentApplicationResponse> result = PageResponse.of(reviewViews.pendingViews(), page, size);
        return new ExportPage(rowsOf(result.items(), includePersonalData), result.totalElements());
    }

    public ExportPage readResolved(String status, String search, int page, int size, boolean includePersonalData) {
        ProgramEnrollmentApplicationPage result = history.searchResolved(status, search, page, size);
        return new ExportPage(rowsOf(result.items(), includePersonalData), result.totalElements());
    }

    private static List<List<String>> rowsOf(List<ProgramEnrollmentApplicationResponse> applications, boolean includePersonalData) {
        return applications.stream().map(application -> rowOf(application, includePersonalData)).toList();
    }

    private static List<String> rowOf(ProgramEnrollmentApplicationResponse application, boolean includePersonalData) {
        List<String> row = new ArrayList<>(List.of(
                orEmpty(application.studentFullName()), orEmpty(application.studentEmail()), orEmpty(application.programName()),
                orEmpty(application.programCohortName()), statusLabel(application.status()),
                dateOf(application.requestedAt()), dateOf(application.decidedAt()), orEmpty(application.decidedByName()),
                orEmpty(application.rejectionReason()),
                application.documentation() == null ? "" : application.documentation().complete() ? "Sí" : "No"));
        if (includePersonalData) {
            row.add(orEmpty(application.studentDni()));
        }
        return row;
    }

    private static String statusLabel(String status) {
        return switch (status) {
            case "PENDING" -> "Pendiente";
            case "APPROVED" -> "Aprobada";
            case "REJECTED" -> "Rechazada";
            case "EXPIRED" -> "Vencida";
            default -> status;
        };
    }

    private static String dateOf(LocalDateTime value) {
        return value == null ? "" : value.format(DATE);
    }

    private static String orEmpty(String value) {
        return value == null ? "" : value;
    }
}
