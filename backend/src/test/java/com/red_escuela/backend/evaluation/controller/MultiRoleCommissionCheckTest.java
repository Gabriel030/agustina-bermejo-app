package com.red_escuela.backend.evaluation.controller;

import com.red_escuela.backend.academicstructure.entity.Instructor;
import com.red_escuela.backend.academicstructure.service.CurrentInstructorService;
import com.red_escuela.backend.evaluation.domain.ClosureViewerProfile;
import com.red_escuela.backend.evaluation.usecase.closure.GetClosureSheetCommand;
import com.red_escuela.backend.evaluation.usecase.closure.GetClosureSheetUseCase;
import com.red_escuela.backend.shared.permission.PermissionGate;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.Arrays;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MultiRoleCommissionCheckTest {

    private final CurrentInstructorService currentInstructorService = mock(CurrentInstructorService.class);

    private Authentication authenticatedWith(String... roles) {
        return new UsernamePasswordAuthenticationToken("7", "n/a",
                Arrays.stream(roles).map(SimpleGrantedAuthority::new).toList());
    }

    private void currentInstructorIs(long id) {
        Instructor instructor = mock(Instructor.class);
        when(instructor.getId()).thenReturn(id);
        when(currentInstructorService.resolveCurrentInstructor()).thenReturn(instructor);
    }

    private PermissionGate gateGrantingStaffViewTo(Set<String> staffRoles) {
        PermissionGate gate = mock(PermissionGate.class);
        when(gate.allows(any(Authentication.class), eq("evaluation.view_closure_as_staff"))).thenAnswer(invocation ->
                ((Authentication) invocation.getArgument(0)).getAuthorities().stream()
                        .anyMatch(authority -> staffRoles.contains(authority.getAuthority())));
        return gate;
    }

    private GetClosureSheetCommand readClosureSheetAs(String... roles) {
        GetClosureSheetUseCase getClosureSheet = mock(GetClosureSheetUseCase.class);
        CommissionClosureController controller = new CommissionClosureController(getClosureSheet, null, null, null,
                null, null, null, null, null, currentInstructorService,
                gateGrantingStaffViewTo(Set.of("ROLE_PRECEPTOR", "ROLE_ADMINISTRATIVO", "ROLE_DIRECTOR")));
        controller.getProgramSectionClosureSheet(10L, authenticatedWith(roles));
        ArgumentCaptor<GetClosureSheetCommand> captor = ArgumentCaptor.forClass(GetClosureSheetCommand.class);
        verify(getClosureSheet).get(captor.capture());
        return captor.getValue();
    }

    @Test
    void teacherWithStaffRoleKeepsStaffViewOnClosureSheet() {
        GetClosureSheetCommand command = readClosureSheetAs("ROLE_DOCENTE", "ROLE_DIRECTOR");

        assertThat(command.viewer()).isEqualTo(ClosureViewerProfile.STAFF);
        assertThat(command.instructorId()).isNull();
        verify(currentInstructorService, never()).resolveCurrentInstructor();
    }

    @Test
    void teacherOnlyMustBelongToTheCommissionOnClosureSheet() {
        currentInstructorIs(55L);

        GetClosureSheetCommand command = readClosureSheetAs("ROLE_DOCENTE");

        assertThat(command.viewer()).isEqualTo(ClosureViewerProfile.TEACHER);
        assertThat(command.instructorId()).isEqualTo(55L);
    }

    @Test
    void teacherWithStudentRoleMustBelongToTheCommissionOnClosureSheet() {
        currentInstructorIs(55L);

        GetClosureSheetCommand command = readClosureSheetAs("ROLE_DOCENTE", "ROLE_ALUMNO");

        assertThat(command.viewer()).isEqualTo(ClosureViewerProfile.TEACHER);
        assertThat(command.instructorId()).isEqualTo(55L);
    }

    @Test
    void staffWithoutTeacherRoleKeepsFullAccessOnClosureSheet() {
        GetClosureSheetCommand command = readClosureSheetAs("ROLE_PRECEPTOR");

        assertThat(command.viewer()).isEqualTo(ClosureViewerProfile.STAFF);
        assertThat(command.instructorId()).isNull();
        verify(currentInstructorService, never()).resolveCurrentInstructor();
    }

}
