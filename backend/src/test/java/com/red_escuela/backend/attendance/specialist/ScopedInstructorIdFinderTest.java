package com.red_escuela.backend.attendance.specialist;

import com.red_escuela.backend.academicstructure.api.CurrentInstructorIdFinder;
import com.red_escuela.backend.shared.scope.DataScopeResolver;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ScopedInstructorIdFinderTest {

    private final DataScopeResolver dataScopeResolver = mock(DataScopeResolver.class);
    private final CurrentInstructorIdFinder currentInstructorIdFinder = mock(CurrentInstructorIdFinder.class);
    private final ScopedInstructorIdFinder finder = new ScopedInstructorIdFinder(dataScopeResolver, currentInstructorIdFinder);

    private void accessAllIs(boolean unrestricted) {
        when(dataScopeResolver.hasUnrestrictedAccess(ScopedInstructorIdFinder.ACCESS_ALL_SECTIONS_PERMISSION)).thenReturn(unrestricted);
    }

    @Test
    void givenUnrestrictedScope_whenFindingTheScopedInstructor_thenNoInstructorFilterApplies() {
        accessAllIs(true);

        assertThat(finder.instructorIdWhenScoped()).isNull();
    }

    @Test
    void givenLimitedScopeOfAnInstructor_whenFindingTheScopedInstructor_thenTheInstructorIdIsReturned() {
        accessAllIs(false);
        when(currentInstructorIdFinder.findCurrentInstructorId()).thenReturn(Optional.of(42L));

        assertThat(finder.instructorIdWhenScoped()).isEqualTo(42L);
    }

    @Test
    void givenLimitedScopeOfAPersonThatIsNotAnInstructor_whenFindingTheScopedInstructor_thenTheNoInstructorMarkerIsReturned() {
        accessAllIs(false);
        when(currentInstructorIdFinder.findCurrentInstructorId()).thenReturn(Optional.empty());

        assertThat(finder.instructorIdWhenScoped()).isEqualTo(ScopedInstructorIdFinder.NO_INSTRUCTOR_ID);
    }
}
