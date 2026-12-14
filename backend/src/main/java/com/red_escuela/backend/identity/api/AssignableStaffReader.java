package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.repository.PersonSpecifications;
import com.red_escuela.backend.shared.domain.StatusType;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(readOnly = true)
public class AssignableStaffReader {

    private final PersonRepository personRepository;

    public AssignableStaffReader(PersonRepository personRepository) {
        this.personRepository = personRepository;
    }

    public List<AssignableStaffHit> findActiveWithRoles(Set<String> roles) {
        Specification<Person> spec = Specification
                .where(PersonSpecifications.withRoleIn(roles))
                .and(PersonSpecifications.withStatus(StatusType.ACTIVE));
        return personRepository.findAll(spec, Sort.by("lastname", "name").and(Sort.by("id"))).stream()
                .distinct()
                .map(person -> new AssignableStaffHit(person.getId(), person.getName(), person.getLastname()))
                .toList();
    }
}
