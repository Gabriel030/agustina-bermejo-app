package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.api.PreceptorCoverageTargetDescription;
import com.red_escuela.backend.identity.api.PreceptorCoverageTargetPort;
import com.red_escuela.backend.identity.api.StaffSectionLink;
import com.red_escuela.backend.identity.api.StaffSectionsPort;
import com.red_escuela.backend.identity.dto.StaffSectionAssignmentRole;
import com.red_escuela.backend.identity.dto.StaffSectionResponse;
import com.red_escuela.backend.identity.dto.StaffSectionsResponse;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.PreceptorAssignment;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.events.PreceptorTargetKind;
import com.red_escuela.backend.identity.exception.PersonNotFoundException;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.repository.PreceptorAssignmentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StaffSectionsReaderTest {
    @Mock
    private PersonRepository personRepository;
    @Mock
    private PreceptorAssignmentRepository preceptorAssignmentRepository;
    @Mock
    private StaffRoleAssignmentPolicy staffRoleAssignmentPolicy;
    @Mock
    private PreceptorCoverageTargetPort preceptorCoverageTargetPort;
    @Mock
    private StaffSectionsPort staffSectionsPort;
    @InjectMocks
    private StaffSectionsReader reader;

    @Test
    void splitsTeachingAndPreceptorshipsIntoCurrentAndPast() {
        visiblePerson("DOCENTE");
        when(staffSectionsPort.findTeachingSections(7L)).thenReturn(List.of(
                new StaffSectionLink(PreceptorTargetKind.SUBJECT_SECTION, 1L, true),
                new StaffSectionLink(PreceptorTargetKind.SUBJECT_SECTION, 2L, false)));
        when(preceptorAssignmentRepository.findByPersonId(7L)).thenReturn(List.of(
                PreceptorAssignment.builder().courseSectionId(3L).build(),
                PreceptorAssignment.builder().courseSectionId(4L).build()));
        when(staffSectionsPort.findEndedTargetIds(PreceptorTargetKind.COURSE_SECTION, List.of(3L, 4L)))
                .thenReturn(Set.of(4L));
        when(preceptorCoverageTargetPort.describe(PreceptorTargetKind.SUBJECT_SECTION, List.of(1L, 2L)))
                .thenReturn(Map.of(
                        1L, new PreceptorCoverageTargetDescription("Comisión B", "Anatomía", "B-1"),
                        2L, new PreceptorCoverageTargetDescription("Comisión Vieja", "Anatomía")));
        when(preceptorCoverageTargetPort.describe(PreceptorTargetKind.COURSE_SECTION, List.of(3L, 4L)))
                .thenReturn(Map.of(
                        3L, new PreceptorCoverageTargetDescription("Comisión A", "Curso"),
                        4L, new PreceptorCoverageTargetDescription("Comisión Cerrada", "Curso")));

        StaffSectionsResponse response = reader.read(7L);

        assertThat(response.current()).extracting(StaffSectionResponse::name, StaffSectionResponse::role)
                .containsExactly(
                        tuple("Comisión A", StaffSectionAssignmentRole.PRECEPTOR),
                        tuple("Comisión B", StaffSectionAssignmentRole.TEACHER));
        assertThat(response.past()).extracting(StaffSectionResponse::name)
                .containsExactly("Comisión Cerrada", "Comisión Vieja");
    }

    @Test
    void personWithoutSectionsGetsEmptyLists() {
        visiblePerson("PRECEPTOR");

        StaffSectionsResponse response = reader.read(7L);

        assertThat(response.current()).isEmpty();
        assertThat(response.past()).isEmpty();
    }

    @Test
    void unknownPersonIsRejected() {
        when(personRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reader.read(9L)).isInstanceOf(PersonNotFoundException.class);
    }

    @Test
    void personOutsideTheActorVisibleRolesIsRejected() {
        personWithRole("ADMINISTRATIVO");
        when(staffRoleAssignmentPolicy.visibleRolesForCurrentActor()).thenReturn(Set.of("DOCENTE"));

        assertThatThrownBy(() -> reader.read(7L)).isInstanceOf(PersonNotFoundException.class);
    }

    private void visiblePerson(String roleName) {
        personWithRole(roleName);
        when(staffRoleAssignmentPolicy.visibleRolesForCurrentActor()).thenReturn(Set.of(roleName));
    }

    private void personWithRole(String roleName) {
        Person person = mock(Person.class);
        Role role = mock(Role.class);
        when(role.getName()).thenReturn(roleName);
        when(person.getRoles()).thenReturn(Set.of(role));
        when(personRepository.findById(7L)).thenReturn(Optional.of(person));
    }
}
