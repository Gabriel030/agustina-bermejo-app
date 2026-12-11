package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.repository.PersonSpecifications;
import com.red_escuela.backend.identity.specialist.StaffRoleAssignmentPolicy;
import com.red_escuela.backend.shared.domain.StatusType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(readOnly = true)
public class StaffSearchReader {

    private final PersonRepository personRepository;
    private final StaffRoleAssignmentPolicy staffRoleAssignmentPolicy;

    public StaffSearchReader(PersonRepository personRepository, StaffRoleAssignmentPolicy staffRoleAssignmentPolicy) {
        this.personRepository = personRepository;
        this.staffRoleAssignmentPolicy = staffRoleAssignmentPolicy;
    }

    public StaffSearchPage search(String query, int limit) {
        Specification<Person> spec = Specification
                .where(PersonSpecifications.withRoleIn(staffRoleAssignmentPolicy.visibleRolesForCurrentActor()))
                .and(PersonSpecifications.withStatus(StatusType.ACTIVE))
                .and(PersonSpecifications.withEveryTerm(query));
        Page<Person> page = personRepository.findAll(spec, PageRequest.of(0, limit, Sort.by("lastname", "name").and(Sort.by("id"))));
        return new StaffSearchPage(page.getContent().stream()
                .map(person -> new StaffSearchHit(person.getId(), person.getName(), person.getLastname(),
                        staffRoleAssignmentPolicy.resolveStaffRole(person)))
                .toList(), page.getTotalElements());
    }
}
