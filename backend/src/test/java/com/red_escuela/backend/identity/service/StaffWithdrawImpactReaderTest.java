package com.red_escuela.backend.identity.service;

import com.red_escuela.backend.identity.api.TeachingAssignmentKind;
import com.red_escuela.backend.identity.api.TeachingAssignmentView;
import com.red_escuela.backend.identity.dto.StaffWithdrawImpactResponse;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.exception.PersonNotFoundException;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.repository.PreceptorAssignmentRepository;
import com.red_escuela.backend.identity.specialist.StaffRoleAssignmentPolicy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.LongStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StaffWithdrawImpactReaderTest {
    @Mock
    private PersonRepository personRepository;
    @Mock
    private PreceptorAssignmentRepository preceptorAssignmentRepository;
    @Mock
    private StaffTeachingAssignmentsReader staffTeachingAssignmentsReader;
    @Mock
    private StaffRoleAssignmentPolicy staffRoleAssignmentPolicy;
    @InjectMocks
    private StaffWithdrawImpactReader reader;

    @Test
    void countsEveryAssignmentAndListsOnlyTheFirstFive() {
        Role role = mock(Role.class);
        when(role.isAssignableStaff()).thenReturn(true);
        when(role.getName()).thenReturn("DOCENTE");
        Person person = mock(Person.class);
        when(person.getRoles()).thenReturn(Set.of(role));
        when(personRepository.findById(7L)).thenReturn(Optional.of(person));
        when(staffTeachingAssignmentsReader.readActiveAssignments(7L)).thenReturn(LongStream.rangeClosed(1, 6)
                .mapToObj(id -> new TeachingAssignmentView(TeachingAssignmentKind.values()[0], id, "Comisión " + id))
                .toList());
        when(preceptorAssignmentRepository.countByPersonId(7L)).thenReturn(2);

        StaffWithdrawImpactResponse impact = reader.read(7L);

        assertThat(impact.teachingAssignmentCount()).isEqualTo(6);
        assertThat(impact.teachingAssignments()).hasSize(5);
        assertThat(impact.preceptorAssignmentCount()).isEqualTo(2);
    }

    @Test
    void unknownPersonIsRejected() {
        when(personRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reader.read(9L)).isInstanceOf(PersonNotFoundException.class);
    }

    @Test
    void personWithoutStaffRoleIsRejected() {
        Person person = mock(Person.class);
        when(person.getRoles()).thenReturn(Set.of());
        when(personRepository.findById(8L)).thenReturn(Optional.of(person));

        assertThatThrownBy(() -> reader.read(8L)).isInstanceOf(PersonNotFoundException.class);
    }
}
