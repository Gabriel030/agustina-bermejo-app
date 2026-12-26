package com.red_escuela.backend.reports.specialist;

import com.red_escuela.backend.enrollment.api.StudentRosterRowView;
import com.red_escuela.backend.reports.domain.StudentRosterEntry;
import com.red_escuela.backend.reports.dto.RegularNotAttendingResponse;
import com.red_escuela.backend.reports.dto.StudentRosterResponse;
import com.red_escuela.backend.shared.export.ExportPage;

import java.util.ArrayList;
import java.util.List;

public final class StudentRosterRows {

    private StudentRosterRows() {
    }

    public static StudentRosterResponse.Row rosterResponseRowOf(StudentRosterEntry entry) {
        StudentRosterRowView row = entry.row();
        return new StudentRosterResponse.Row(row.enrollmentId(), row.studentId(), row.lastname(), row.name(),
                row.documentNumber(), row.cohortCode(), row.entryYear(), entry.condition().name(), row.activeSubjectCount());
    }

    public static RegularNotAttendingResponse.Row regularNotAttendingResponseRowOf(StudentRosterEntry entry) {
        StudentRosterRowView row = entry.row();
        return new RegularNotAttendingResponse.Row(row.enrollmentId(), row.studentId(), row.lastname(), row.name(),
                row.documentNumber(), row.cohortCode(), row.entryYear());
    }

    public static List<String> rosterHeaders(boolean includePersonalData) {
        List<String> headers = identificationHeaders(includePersonalData);
        headers.addAll(List.of("Cohorte", "Año de ingreso", "Condición", "Materias en curso"));
        return headers;
    }

    public static List<String> regularNotAttendingHeaders(boolean includePersonalData) {
        List<String> headers = identificationHeaders(includePersonalData);
        headers.addAll(List.of("Cohorte", "Año de ingreso"));
        return headers;
    }

    public static List<String> rosterExportRowOf(StudentRosterEntry entry, boolean includePersonalData) {
        List<String> values = regularNotAttendingExportRowOf(entry, includePersonalData);
        values.add(entry.condition().label());
        values.add(String.valueOf(entry.row().activeSubjectCount()));
        return values;
    }

    public static List<String> regularNotAttendingExportRowOf(StudentRosterEntry entry, boolean includePersonalData) {
        StudentRosterRowView row = entry.row();
        List<String> values = new ArrayList<>();
        values.add(row.lastname() + ", " + row.name());
        if (includePersonalData) {
            values.add(row.documentNumber() == null ? "" : row.documentNumber());
        }
        values.add(row.cohortCode() == null ? "" : row.cohortCode());
        values.add(row.entryYear() == null ? "" : String.valueOf(row.entryYear()));
        return values;
    }

    public static ExportPage exportPageOf(List<List<String>> rows, int page, int size) {
        int from = (int) Math.min((long) page * size, rows.size());
        int to = Math.min(from + size, rows.size());
        return new ExportPage(rows.subList(from, to), rows.size());
    }

    private static List<String> identificationHeaders(boolean includePersonalData) {
        List<String> headers = new ArrayList<>(List.of("Alumno"));
        if (includePersonalData) {
            headers.add("DNI");
        }
        return headers;
    }
}
