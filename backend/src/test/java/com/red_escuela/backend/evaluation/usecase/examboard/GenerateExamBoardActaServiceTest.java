package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.academicstructure.api.CurrentInstructorIdFinder;
import com.red_escuela.backend.evaluation.dto.ExamBoardActaFile;
import com.red_escuela.backend.evaluation.specialist.ExamBoardActaExporter;
import com.red_escuela.backend.evaluation.specialist.ExamBoardManager;
import com.red_escuela.backend.evaluation.specialist.ExamBoardTribunalScopeResolver;
import com.red_escuela.backend.evaluation.specialist.PermissionGateFixture;
import com.red_escuela.backend.shared.permission.PermissionGate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GenerateExamBoardActaServiceTest {

    private static final long TEACHER_INSTRUCTOR_ID = 9L;
    private static final long BOARD_ID = 5L;

    private final ExamBoardActaExporter exporter = mock(ExamBoardActaExporter.class);
    private final CurrentInstructorIdFinder instructorIdFinder = mock(CurrentInstructorIdFinder.class);
    private final ExamBoardActaFile teacherScopedActa = new ExamBoardActaFile("teacher.pdf", new byte[] {1});
    private final ExamBoardActaFile fullActa = new ExamBoardActaFile("full.pdf", new byte[] {2});

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private void authenticateWith(String role) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("7", "n/a", List.of(new SimpleGrantedAuthority(role))));
    }

    private GenerateExamBoardActaService serviceOver(PermissionGate gate) {
        when(instructorIdFinder.findCurrentInstructorId()).thenReturn(Optional.of(TEACHER_INSTRUCTOR_ID));
        when(exporter.export(BOARD_ID, TEACHER_INSTRUCTOR_ID)).thenReturn(teacherScopedActa);
        when(exporter.export(BOARD_ID, null)).thenReturn(fullActa);
        ExamBoardTribunalScopeResolver resolver = new ExamBoardTribunalScopeResolver(gate, instructorIdFinder, mock(ExamBoardManager.class));
        return new GenerateExamBoardActaService(exporter, resolver);
    }

    @Test
    void givenLegacyAndTeacher_whenGenerate_thenActaIsScopedToTheirTribunal() {
        GenerateExamBoardActaService service = serviceOver(PermissionGateFixture.legacyGate());
        authenticateWith("ROLE_DOCENTE");

        assertThat(service.generate(new GenerateExamBoardActaCommand(BOARD_ID))).isSameAs(teacherScopedActa);
    }

    @Test
    void givenLegacyAndPreceptor_whenGenerate_thenActaIsNotScoped() {
        GenerateExamBoardActaService service = serviceOver(PermissionGateFixture.legacyGate());
        authenticateWith("ROLE_PRECEPTOR");

        assertThat(service.generate(new GenerateExamBoardActaCommand(BOARD_ID))).isSameAs(fullActa);
    }

    @Test
    void givenEnforceAndTeacherWithoutReadAll_whenGenerate_thenActaIsScopedToTheirTribunal() {
        Map<String, Set<String>> grants = Map.of("DOCENTE", Set.of("evaluation.read_exam_boards"));
        GenerateExamBoardActaService service = serviceOver(PermissionGateFixture.enforcingEvaluationGate(grants, "DOCENTE"));
        authenticateWith("ROLE_DOCENTE");

        assertThat(service.generate(new GenerateExamBoardActaCommand(BOARD_ID))).isSameAs(teacherScopedActa);
    }

    @Test
    void givenEnforceAndRoleWithReadAll_whenGenerate_thenActaIsNotScoped() {
        Map<String, Set<String>> grants = Map.of("COORDINADOR", Set.of("evaluation.read_all_exam_boards"));
        GenerateExamBoardActaService service = serviceOver(PermissionGateFixture.enforcingEvaluationGate(grants, "COORDINADOR"));
        authenticateWith("ROLE_COORDINADOR");

        assertThat(service.generate(new GenerateExamBoardActaCommand(BOARD_ID))).isSameAs(fullActa);
    }
}
