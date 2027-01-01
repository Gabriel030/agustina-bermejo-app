package com.red_escuela.backend.notification.broadcast.audience.specialist;

import com.red_escuela.backend.identity.api.PersonAudienceFinder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StaffRoleSegmentStrategyInheritanceTest {

    private final PersonAudienceFinder finder = mock(PersonAudienceFinder.class);
    private final StaffRoleSegmentStrategy strategy = new StaffRoleSegmentStrategy(finder);

    @BeforeEach
    void treatEveryRoleAsStaff() {
        when(finder.isStaffRole(anyString())).thenReturn(true);
    }

    @Test
    void administrativeSegmentIncludesSubdirectors() {
        when(finder.personIdsByRoleName("ADMINISTRATIVO")).thenReturn(Set.of(1L, 2L));
        when(finder.personIdsByRoleName("SUBDIRECTOR")).thenReturn(Set.of(9L));

        assertThat(strategy.resolvePersonIds("ADMINISTRATIVO")).containsExactlyInAnyOrder(1L, 2L, 9L);
    }

    @Test
    void subdirectorSegmentStaysSeparateAndExcludesAdministratives() {
        when(finder.personIdsByRoleName("ADMINISTRATIVO")).thenReturn(Set.of(1L, 2L));
        when(finder.personIdsByRoleName("SUBDIRECTOR")).thenReturn(Set.of(9L));

        assertThat(strategy.resolvePersonIds("SUBDIRECTOR")).containsExactly(9L);
        verify(finder, never()).personIdsByRoleName("ADMINISTRATIVO");
    }

    @Test
    void personWithBothRolesAppearsOnce() {
        when(finder.personIdsByRoleName("ADMINISTRATIVO")).thenReturn(Set.of(1L, 9L));
        when(finder.personIdsByRoleName("SUBDIRECTOR")).thenReturn(Set.of(9L));

        assertThat(strategy.resolvePersonIds("ADMINISTRATIVO")).containsExactlyInAnyOrder(1L, 9L);
    }

    @Test
    void otherSegmentsDoNotExpand() {
        when(finder.personIdsByRoleName("DOCENTE")).thenReturn(Set.of(3L));
        when(finder.personIdsByRoleName("DIRECTOR")).thenReturn(Set.of(4L));

        assertThat(strategy.resolvePersonIds("DOCENTE")).containsExactly(3L);
        assertThat(strategy.resolvePersonIds("DIRECTOR")).containsExactly(4L);
        verify(finder, never()).personIdsByRoleName("SUBDIRECTOR");
        verify(finder, never()).personIdsByRoleName("ADMINISTRATIVO");
    }
}
