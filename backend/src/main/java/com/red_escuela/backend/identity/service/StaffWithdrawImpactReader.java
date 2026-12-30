package com.red_escuela.backend.identity.service;

import com.red_escuela.backend.identity.api.TeachingAssignmentView;
import com.red_escuela.backend.identity.dto.StaffTeachingAssignmentResponse;
import com.red_escuela.backend.identity.dto.StaffWithdrawImpactResponse;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.exception.PersonNotFoundException;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.repository.PreceptorAssignmentRepository;
import com.red_escuela.backend.identity.specialist.StaffRoleAssignmentPolicy;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class StaffWithdrawImpactReader {
    private static final int SHORT_LIST_SIZE = 5;

    private final PersonRepository personRepository;
    private final PreceptorAssignmentRepository preceptorAssignmentRepository;
    private final StaffTeachingAssignmentsReader staffTeachingAssignmentsReader;
    private final StaffRoleAssignmentPolicy staffRoleAssignmentPolicy;

    public StaffWithdrawImpactReader(PersonRepository personRepository,
                                     PreceptorAssignmentRepository preceptorAssignmentRepository,
                                     StaffTeachingAssignmentsReader staffTeachingAssignmentsReader,
                                     StaffRoleAssignmentPolicy staffRoleAssignmentPolicy) {
        this.personRepository = personRepository;
        this.preceptorAssignmentRepository = preceptorAssignmentRepository;
        this.staffTeachingAssignmentsReader = staffTeachingAssignmentsReader;
        this.staffRoleAssignmentPolicy = staffRoleAssignmentPolicy;
    }

    @Transactional(readOnly = true)
    public StaffWithdrawImpactResponse read(Long personId) {
        Person person = personRepository.findById(personId)
                .orElseThrow(() -> new PersonNotFoundException(personId));
        String staffRole = person.getRoles().stream()
                .filter(Role::isAssignableStaff)
                .map(Role::getName)
                .findFirst()
                .orElseThrow(() -> new PersonNotFoundException(personId));
        staffRoleAssignmentPolicy.requireManageableOrNotFound(personId, List.of(staffRole));
        List<TeachingAssignmentView> assignments = staffTeachingAssignmentsReader.readActiveAssignments(personId);
        List<StaffTeachingAssignmentResponse> shortList = assignments.stream()
                .limit(SHORT_LIST_SIZE)
                .map(assignment -> new StaffTeachingAssignmentResponse(assignment.kind(), assignment.referenceId(),
                        assignment.label()))
                .toList();
        return new StaffWithdrawImpactResponse(assignments.size(), shortList,
                preceptorAssignmentRepository.countByPersonId(personId));
    }
}
