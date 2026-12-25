package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.repository.PersonSpecifications;
import com.red_escuela.backend.shared.domain.StatusType;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(readOnly = true)
public class StaffSetupCounter {

    private final PersonRepository personRepository;

    public StaffSetupCounter(PersonRepository personRepository) {
        this.personRepository = personRepository;
    }

    public long countActiveAdministrativeStaff() {
        return personRepository.count(active(PersonSpecifications.withAdministrativeRole()));
    }

    public long countActiveTeachers() {
        return personRepository.count(active(PersonSpecifications.withTeachingRole()));
    }

    public long countActivePreceptors() {
        return personRepository.count(active(PersonSpecifications.withPreceptorAssignmentRole()));
    }

    private Specification<Person> active(Specification<Person> withRole) {
        return Specification.where(withRole)
                .and(PersonSpecifications.withStatus(StatusType.ACTIVE));
    }
}
