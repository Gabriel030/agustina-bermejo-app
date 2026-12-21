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
        return personRepository.count(activeWithRole("ADMINISTRATIVO").or(activeWithRole("SUBDIRECTOR")));
    }

    public long countActiveTeachers() {
        return personRepository.count(activeWithRole("DOCENTE"));
    }

    public long countActivePreceptors() {
        return personRepository.count(activeWithRole("PRECEPTOR"));
    }

    private Specification<Person> activeWithRole(String roleName) {
        return Specification.where(PersonSpecifications.withRoleNamed(roleName))
                .and(PersonSpecifications.withStatus(StatusType.ACTIVE));
    }
}
