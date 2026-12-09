package com.red_escuela.backend.security;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class AuthorizationMatrixTwinSymmetryTest {

    private static final String PROGRAM_SEGMENT = "program-sections";
    private static final String COURSE_SEGMENT = "course-sections";

    @Test
    void programAndCourseSectionTwinsShareTheirOwnership() {
        List<AuthorizationMatrixRow> rows = AuthorizationMatrixFile.read();

        assertThat(rows.stream().filter(row -> row.path().contains(PROGRAM_SEGMENT)).count()).isPositive();
        assertThat(findAsymmetries(rows)).isEmpty();
    }

    @Test
    void asymmetryInExpectationOrOwnershipIsReportedNamingTheTwins() {
        AuthorizationMatrixRow program = row("POST", "/program-sections/{id}/attendance", AccessExpectation.ALLOW, "");
        AuthorizationMatrixRow course = row("POST", "/course-sections/{id}/attendance", AccessExpectation.OWNER, "course-section-instructor");

        assertThat(findAsymmetries(List.of(program, course)))
                .hasSize(2)
                .allMatch(message -> message.contains("POST /program-sections/{id}/attendance <-> POST /course-sections/{id}/attendance"))
                .anyMatch(message -> message.contains("DOCENTE ALLOW vs OWNER"))
                .anyMatch(message -> message.contains("ownership '' vs 'course-section-instructor'"));
    }

    @Test
    void twinsWithTheSameExpectationAndEquivalentOwnershipAreSymmetric() {
        AuthorizationMatrixRow program = row("GET", "/program-sections/{id}/roster", AccessExpectation.OWNER, "section-instructor");
        AuthorizationMatrixRow course = row("GET", "/course-sections/{id}/roster", AccessExpectation.OWNER, "course-section-instructor");

        assertThat(findAsymmetries(List.of(program, course))).isEmpty();
    }

    @Test
    void programRowWithoutCourseTwinIsIgnored() {
        AuthorizationMatrixRow program = row("GET", "/program-sections/{id}/only-program", AccessExpectation.ALLOW, "");

        assertThat(findAsymmetries(List.of(program))).isEmpty();
    }

    private static List<String> findAsymmetries(List<AuthorizationMatrixRow> rows) {
        Map<String, AuthorizationMatrixRow> rowsByKey = rows.stream()
                .collect(Collectors.toMap(AuthorizationMatrixRow::key, Function.identity(), (first, second) -> first));
        List<String> asymmetries = new ArrayList<>();
        for (AuthorizationMatrixRow program : rows) {
            if (!program.path().contains(PROGRAM_SEGMENT)) {
                continue;
            }
            AuthorizationMatrixRow course = rowsByKey.get(program.method() + " " + program.path().replace(PROGRAM_SEGMENT, COURSE_SEGMENT));
            if (course == null) {
                continue;
            }
            String pair = program.key() + " <-> " + course.key();
            if (program.anonymous() != course.anonymous()) {
                asymmetries.add(pair + ": anonymous " + program.anonymous() + " vs " + course.anonymous());
            }
            for (MatrixRole role : MatrixRole.values()) {
                if (program.byRole().get(role) != course.byRole().get(role)) {
                    asymmetries.add(pair + ": " + role + " " + program.byRole().get(role) + " vs " + course.byRole().get(role));
                }
            }
            if (!normalizedOwnership(program).equals(normalizedOwnership(course))) {
                asymmetries.add(pair + ": ownership '" + program.ownership() + "' vs '" + course.ownership() + "'");
            }
        }
        return asymmetries;
    }

    private static String normalizedOwnership(AuthorizationMatrixRow row) {
        return row.ownership().replace("course-section", "section");
    }

    private static AuthorizationMatrixRow row(String method, String path, AccessExpectation instructorExpectation, String ownership) {
        Map<MatrixRole, AccessExpectation> byRole = new java.util.EnumMap<>(MatrixRole.class);
        for (MatrixRole role : MatrixRole.values()) {
            byRole.put(role, role == MatrixRole.DOCENTE ? instructorExpectation : AccessExpectation.DENY);
        }
        return new AuthorizationMatrixRow(method, path, AccessExpectation.DENY, byRole, ownership, "");
    }
}
