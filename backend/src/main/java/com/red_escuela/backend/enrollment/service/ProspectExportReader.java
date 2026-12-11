package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.dto.ProspectListItemResponse;
import com.red_escuela.backend.enrollment.entity.DocumentType;
import com.red_escuela.backend.shared.export.ExportPage;
import com.red_escuela.backend.shared.pagination.PageResponse;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ProspectExportReader {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ProspectService prospectService;

    public ProspectExportReader(ProspectService prospectService) {
        this.prospectService = prospectService;
    }

    public static List<String> headers(boolean includePersonalData) {
        List<String> headers = new ArrayList<>(List.of("Apellido", "Nombre", "Correo", "Correo verificado",
                "Fecha de registro", "Documentación faltante"));
        if (includePersonalData) {
            headers.add("Teléfono");
        }
        return headers;
    }

    public ExportPage readPage(String search, int page, int size, boolean includePersonalData) {
        PageResponse<ProspectListItemResponse> result = prospectService.listProspects(search, page, size);
        return new ExportPage(result.items().stream().map(prospect -> rowOf(prospect, includePersonalData)).toList(),
                result.totalElements());
    }

    private static List<String> rowOf(ProspectListItemResponse prospect, boolean includePersonalData) {
        List<String> row = new ArrayList<>(List.of(
                orEmpty(prospect.apellido()), orEmpty(prospect.nombre()), orEmpty(prospect.email()),
                Boolean.TRUE.equals(prospect.emailVerified()) ? "Sí" : "No",
                prospect.registeredAt() == null ? "" : prospect.registeredAt().format(DATE),
                prospect.missingDocuments().stream().map(ProspectExportReader::documentLabel).collect(Collectors.joining(", "))));
        if (includePersonalData) {
            row.add(orEmpty(prospect.telefono()));
        }
        return row;
    }

    private static String documentLabel(DocumentType type) {
        return switch (type) {
            case DNI_FRENTE -> "DNI (frente)";
            case DNI_DORSO -> "DNI (dorso)";
            case ANALITICO_SECUNDARIO -> "Analítico secundario";
        };
    }

    private static String orEmpty(String value) {
        return value == null ? "" : value;
    }
}
