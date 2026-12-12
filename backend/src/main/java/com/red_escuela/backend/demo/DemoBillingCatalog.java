package com.red_escuela.backend.demo;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

public final class DemoBillingCatalog {

    public static final String LOGISTICS = "Tecnicatura Superior en Logística y Transporte";
    public static final String SAFETY = "Tecnicatura Superior en Seguridad e Higiene";

    public static final String LOGISTICS_2025 = "A-2025";
    public static final String LOGISTICS_2026 = "A-2026";
    public static final String SAFETY_2025 = "B-2025";
    public static final String SAFETY_2026 = "B-2026";

    public static final int FIRST_BILLED_YEAR = 2025;
    public static final int LAST_BILLED_YEAR = 2026;
    public static final int INSTALLMENTS_PER_YEAR = 10;
    public static final long FIRST_STUDENT_DNI = 41100001L;

    public record ProgramSpec(String name, BigDecimal monthlyPrice, BigDecimal enrollmentFee, List<String> firstYearSubjects) {}

    public record CohortSpec(String key, String programName, int year, String intake, LocalDate admissionStart, LocalDate admissionEnd, LocalDate cursadaStart) {}

    public enum Scenario {
        ON_TIME,
        OVERDUE_BLOCKED,
        OVERDUE_ENABLED_BY_EXCEPTION,
        SCHOLARSHIP,
        WITHDRAWN_MID_YEAR,
        ENROLLMENT_FEE_UNPAID,
        ENROLLMENT_FEE_EXEMPT,
        ANNUAL_UPFRONT,
        RECEIPT_PENDING,
        RECEIPT_APPROVED,
        RECEIPT_REJECTED,
        ENTRY_DISCOUNT,
        CREDIT_BALANCE,
        COHORT_CHANGE,
        PAYMENT_METHOD_DISCOUNT
    }

    public record StudentSpec(String firstName, String lastName, String cohortKey, LocalDate enrollsOn, Scenario scenario) {
        public String username() {
            return normalize(firstName) + "." + normalize(lastName);
        }
    }

    public static final List<ProgramSpec> PROGRAMS = List.of(
            new ProgramSpec(LOGISTICS, new BigDecimal("54000"), new BigDecimal("100000"),
                    List.of("Administración General", "Contabilidad I", "Matemática Aplicada")),
            new ProgramSpec(SAFETY, new BigDecimal("58000"), new BigDecimal("110000"),
                    List.of("Economía", "Informática Aplicada", "Inglés Técnico I")));

    public static final List<CohortSpec> COHORTS = List.of(
            new CohortSpec(LOGISTICS_2025, LOGISTICS, 2025, "FIRST", LocalDate.of(2025, 1, 2), LocalDate.of(2025, 4, 30), LocalDate.of(2025, 3, 3)),
            new CohortSpec(SAFETY_2025, SAFETY, 2025, "SECOND", LocalDate.of(2025, 6, 2), LocalDate.of(2025, 9, 30), LocalDate.of(2025, 8, 4)),
            new CohortSpec(LOGISTICS_2026, LOGISTICS, 2026, "FIRST", LocalDate.of(2026, 1, 2), LocalDate.of(2026, 4, 30), LocalDate.of(2026, 3, 2)),
            new CohortSpec(SAFETY_2026, SAFETY, 2026, "SECOND", LocalDate.of(2026, 6, 1), LocalDate.of(2026, 9, 30), LocalDate.of(2026, 8, 3)));

    public static final List<StudentSpec> STUDENTS = List.of(
            new StudentSpec("Martín", "Olivera", LOGISTICS_2025, LocalDate.of(2025, 2, 10), Scenario.ON_TIME),
            new StudentSpec("Romina", "Cabral", LOGISTICS_2025, LocalDate.of(2025, 2, 11), Scenario.OVERDUE_BLOCKED),
            new StudentSpec("Gonzalo", "Ferrari", LOGISTICS_2025, LocalDate.of(2025, 2, 12), Scenario.OVERDUE_ENABLED_BY_EXCEPTION),
            new StudentSpec("Paula", "Núñez", LOGISTICS_2025, LocalDate.of(2025, 2, 13), Scenario.SCHOLARSHIP),
            new StudentSpec("Iván", "Sosa", LOGISTICS_2025, LocalDate.of(2025, 2, 14), Scenario.WITHDRAWN_MID_YEAR),
            new StudentSpec("Tamara", "Molina", SAFETY_2025, LocalDate.of(2025, 7, 7), Scenario.ENTRY_DISCOUNT),
            new StudentSpec("Federico", "Luna", SAFETY_2025, LocalDate.of(2025, 7, 8), Scenario.RECEIPT_APPROVED),
            new StudentSpec("Micaela", "Ortiz", SAFETY_2025, LocalDate.of(2025, 7, 9), Scenario.RECEIPT_REJECTED),
            new StudentSpec("Esteban", "Rojas", SAFETY_2025, LocalDate.of(2025, 7, 10), Scenario.COHORT_CHANGE),
            new StudentSpec("Darío", "Quiroga", LOGISTICS_2026, LocalDate.of(2026, 2, 9), Scenario.ENROLLMENT_FEE_UNPAID),
            new StudentSpec("Noelia", "Paz", LOGISTICS_2026, LocalDate.of(2026, 2, 10), Scenario.ENROLLMENT_FEE_EXEMPT),
            new StudentSpec("Camila", "Ríos", LOGISTICS_2026, LocalDate.of(2026, 2, 11), Scenario.ANNUAL_UPFRONT),
            new StudentSpec("Lisandro", "Vera", LOGISTICS_2026, LocalDate.of(2026, 2, 12), Scenario.RECEIPT_PENDING),
            new StudentSpec("Julieta", "Ibarra", SAFETY_2026, LocalDate.of(2026, 7, 6), Scenario.CREDIT_BALANCE),
            new StudentSpec("Ramiro", "Cardozo", SAFETY_2026, LocalDate.of(2026, 7, 7), Scenario.PAYMENT_METHOD_DISCOUNT));

    public static ProgramSpec program(String name) {
        return PROGRAMS.stream().filter(program -> program.name().equals(name)).findFirst().orElseThrow();
    }

    public static CohortSpec cohort(String key) {
        return COHORTS.stream().filter(cohort -> cohort.key().equals(key)).findFirst().orElseThrow();
    }

    public static StudentSpec student(Scenario scenario) {
        return STUDENTS.stream().filter(student -> student.scenario() == scenario).findFirst().orElseThrow();
    }

    public static String dniOf(StudentSpec student) {
        return String.valueOf(FIRST_STUDENT_DNI + STUDENTS.indexOf(student));
    }

    private static String normalize(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).replace(' ', '-');
    }

    private DemoBillingCatalog() {}
}
