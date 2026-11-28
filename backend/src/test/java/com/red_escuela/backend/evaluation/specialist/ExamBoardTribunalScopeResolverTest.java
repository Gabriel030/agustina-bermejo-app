package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.api.CurrentInstructorIdFinder;
import com.red_escuela.backend.evaluation.entity.ExamBoard;
import com.red_escuela.backend.evaluation.exception.NotExamBoardTribunalMemberException;
import com.red_escuela.backend.shared.permission.PermissionGate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ExamBoardTribunalScopeResolverTest {

    private static final long TEACHER_INSTRUCTOR_ID = 55L;
    private static final long BOARD_ID = 3L;
    private static final Map<String, Set<String>> GRANTS = Map.of(
            "DOCENTE", Set.of("evaluation.read_exam_boards"),
            "PRECEPTOR", Set.of("evaluation.read_exam_boards", "evaluation.read_all_exam_boards"),
            "DIRECTOR", Set.of("evaluation.read_exam_boards", "evaluation.read_all_exam_boards"),
            "COORDINADOR", Set.of("evaluation.read_exam_boards", "evaluation.read_all_exam_boards"),
            "ADMINISTRATIVO", Set.of("evaluation.read_exam_boards"));

    private final CurrentInstructorIdFinder instructorIdFinder = mock(CurrentInstructorIdFinder.class);
    private final ExamBoardManager examBoardManager = mock(ExamBoardManager.class);

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private void authenticateWith(String... roles) {
        Authentication authentication = new UsernamePasswordAuthenticationToken("7", "n/a", Arrays.stream(roles).map(SimpleGrantedAuthority::new).toList());
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    private void requireCanSeeAs(ExamBoardTribunalScopeResolver resolver, String... roles) {
        authenticateWith(roles);
        resolver.requireCurrentUserCanSee(BOARD_ID);
    }

    private Optional<Long> restrictedAs(ExamBoardTribunalScopeResolver resolver, String... roles) {
        authenticateWith(roles);
        return resolver.restrictedInstructorIdOfCurrentUser(BOARD_ID);
    }

    private List<ExamBoard> listAs(ExamBoardTribunalScopeResolver resolver, String... roles) {
        authenticateWith(roles);
        return resolver.listVisibleToCurrentUser(null);
    }

    private ExamBoardTribunalScopeResolver legacyResolver() {
        return resolverOver(PermissionGateFixture.legacyGate());
    }

    private ExamBoardTribunalScopeResolver enforcingResolver(String... roles) {
        return resolverOver(PermissionGateFixture.enforcingEvaluationGate(GRANTS, roles));
    }

    private ExamBoardTribunalScopeResolver resolverOver(PermissionGate gate) {
        when(instructorIdFinder.findCurrentInstructorId()).thenReturn(Optional.of(TEACHER_INSTRUCTOR_ID));
        return new ExamBoardTribunalScopeResolver(gate, instructorIdFinder, examBoardManager);
    }

    private void teacherIsNotInTheTribunal() {
        doThrow(new NotExamBoardTribunalMemberException(TEACHER_INSTRUCTOR_ID, BOARD_ID))
                .when(examBoardManager).requireTribunalMember(BOARD_ID, TEACHER_INSTRUCTOR_ID);
    }

    @Test
    void givenLegacyAndTeacherInTribunal_whenRequireVisible_thenAllowed() {
        ExamBoardTribunalScopeResolver resolver = legacyResolver();

        assertThatCode(() -> requireCanSeeAs(resolver, "ROLE_DOCENTE")).doesNotThrowAnyException();
    }

    @Test
    void givenLegacyAndTeacherOutsideTribunal_whenRequireVisible_thenRejected() {
        ExamBoardTribunalScopeResolver resolver = legacyResolver();
        teacherIsNotInTheTribunal();

        assertThatThrownBy(() -> requireCanSeeAs(resolver, "ROLE_DOCENTE"))
                .isInstanceOf(NotExamBoardTribunalMemberException.class);
    }

    @Test
    void givenLegacyAndStaff_whenRequireVisible_thenNoTribunalCheck() {
        ExamBoardTribunalScopeResolver resolver = legacyResolver();
        teacherIsNotInTheTribunal();

        assertThatCode(() -> requireCanSeeAs(resolver, "ROLE_PRECEPTOR")).doesNotThrowAnyException();
        assertThatCode(() -> requireCanSeeAs(resolver, "ROLE_ADMINISTRATIVO")).doesNotThrowAnyException();
        assertThatCode(() -> requireCanSeeAs(resolver, "ROLE_DIRECTOR")).doesNotThrowAnyException();
    }

    @Test
    void givenEnforceAndTeacherInTribunal_whenRequireVisible_thenAllowed() {
        ExamBoardTribunalScopeResolver resolver = enforcingResolver("DOCENTE");

        assertThatCode(() -> requireCanSeeAs(resolver, "ROLE_DOCENTE")).doesNotThrowAnyException();
    }

    @Test
    void givenEnforceAndTeacherOutsideTribunal_whenRequireVisible_thenRejected() {
        ExamBoardTribunalScopeResolver resolver = enforcingResolver("DOCENTE");
        teacherIsNotInTheTribunal();

        assertThatThrownBy(() -> requireCanSeeAs(resolver, "ROLE_DOCENTE"))
                .isInstanceOf(NotExamBoardTribunalMemberException.class);
    }

    @Test
    void givenEnforceAndRoleWithReadAllPermission_whenRequireVisible_thenNoTribunalCheck() {
        ExamBoardTribunalScopeResolver resolver = enforcingResolver("COORDINADOR");
        teacherIsNotInTheTribunal();

        assertThatCode(() -> requireCanSeeAs(resolver, "ROLE_COORDINADOR")).doesNotThrowAnyException();
    }

    @Test
    void givenEnforceAndStaffWithoutReadAllPermission_whenRequireVisible_thenRestrictedToTribunal() {
        ExamBoardTribunalScopeResolver resolver = enforcingResolver("ADMINISTRATIVO");
        teacherIsNotInTheTribunal();

        assertThatThrownBy(() -> requireCanSeeAs(resolver, "ROLE_ADMINISTRATIVO"))
                .isInstanceOf(NotExamBoardTribunalMemberException.class);
    }

    @Test
    void givenEnforceAndTeacherAlsoPreceptor_whenRestrictedInstructorId_thenEmpty() {
        ExamBoardTribunalScopeResolver resolver = enforcingResolver("DOCENTE", "PRECEPTOR");

        assertThat(restrictedAs(resolver, "ROLE_DOCENTE", "ROLE_PRECEPTOR")).isEmpty();
    }

    @Test
    void givenLegacyAndTeacher_whenListVisible_thenOnlyTribunalBoards() {
        ExamBoardTribunalScopeResolver resolver = legacyResolver();
        List<ExamBoard> tribunalBoards = List.of(new ExamBoard());
        when(examBoardManager.listForTribunalMember(TEACHER_INSTRUCTOR_ID, null)).thenReturn(tribunalBoards);

        assertThat(listAs(resolver, "ROLE_DOCENTE")).isSameAs(tribunalBoards);
    }

    @Test
    void givenLegacyAndStaff_whenListVisible_thenAllBoards() {
        ExamBoardTribunalScopeResolver resolver = legacyResolver();
        List<ExamBoard> allBoards = List.of(new ExamBoard(), new ExamBoard());
        when(examBoardManager.list(any())).thenReturn(allBoards);

        assertThat(listAs(resolver, "ROLE_PRECEPTOR")).isSameAs(allBoards);
    }

    @Test
    void givenEnforceAndRoleWithReadAllPermission_whenListVisible_thenAllBoards() {
        ExamBoardTribunalScopeResolver resolver = enforcingResolver("COORDINADOR");
        List<ExamBoard> allBoards = List.of(new ExamBoard(), new ExamBoard());
        when(examBoardManager.list(any())).thenReturn(allBoards);

        assertThat(listAs(resolver, "ROLE_COORDINADOR")).isSameAs(allBoards);
    }

    @Test
    void givenEnforceAndTeacher_whenListVisible_thenOnlyTribunalBoards() {
        ExamBoardTribunalScopeResolver resolver = enforcingResolver("DOCENTE");
        List<ExamBoard> tribunalBoards = List.of(new ExamBoard());
        when(examBoardManager.listForTribunalMember(TEACHER_INSTRUCTOR_ID, null)).thenReturn(tribunalBoards);

        assertThat(listAs(resolver, "ROLE_DOCENTE")).isSameAs(tribunalBoards);
    }

    @Test
    void givenLegacyAndTeacherAlsoDirector_whenRequireVisible_thenNoTribunalCheck() {
        ExamBoardTribunalScopeResolver resolver = legacyResolver();
        teacherIsNotInTheTribunal();

        assertThatCode(() -> requireCanSeeAs(resolver, "ROLE_DOCENTE", "ROLE_DIRECTOR")).doesNotThrowAnyException();
    }

    @Test
    void givenLegacyAndTeacherAlsoStudent_whenRequireVisible_thenTribunalCheckApplies() {
        ExamBoardTribunalScopeResolver resolver = legacyResolver();
        teacherIsNotInTheTribunal();

        assertThatThrownBy(() -> requireCanSeeAs(resolver, "ROLE_DOCENTE", "ROLE_ALUMNO"))
                .isInstanceOf(NotExamBoardTribunalMemberException.class);
    }

    @Test
    void givenEnforceAndDirectorWithReadAllGrant_whenRequireVisible_thenNoTribunalCheck() {
        ExamBoardTribunalScopeResolver resolver = enforcingResolver("DIRECTOR");
        teacherIsNotInTheTribunal();

        assertThatCode(() -> requireCanSeeAs(resolver, "ROLE_DIRECTOR")).doesNotThrowAnyException();
    }

    @Test
    void givenEnforceAndStaffWithoutReadAllAndNotInstructor_whenListVisible_thenEmpty() {
        ExamBoardTribunalScopeResolver resolver = enforcingResolver("ADMINISTRATIVO");
        when(instructorIdFinder.findCurrentInstructorId()).thenReturn(Optional.empty());

        assertThat(listAs(resolver, "ROLE_ADMINISTRATIVO")).isEmpty();
    }

    @Test
    void givenEnforceAndStaffWithoutReadAllAndNotInstructor_whenRequireVisible_thenNotTribunalMember() {
        ExamBoardTribunalScopeResolver resolver = enforcingResolver("ADMINISTRATIVO");
        when(instructorIdFinder.findCurrentInstructorId()).thenReturn(Optional.empty());

        assertThatThrownBy(() -> requireCanSeeAs(resolver, "ROLE_ADMINISTRATIVO"))
                .isInstanceOf(NotExamBoardTribunalMemberException.class);
    }
}
