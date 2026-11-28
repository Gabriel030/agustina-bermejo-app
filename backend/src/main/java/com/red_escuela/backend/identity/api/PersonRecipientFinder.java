package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.shared.permission.RoleInheritance;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class PersonRecipientFinder {
    private final PersonRepository personRepository;

    public PersonRecipientFinder(PersonRepository personRepository) {
        this.personRepository = personRepository;
    }

    @Transactional(readOnly = true)
    public List<Person> findByRoleName(String roleName) {
        Set<String> inheritors = RoleInheritance.inheritors(roleName);
        if (inheritors.isEmpty()) {
            return personRepository.findByRolesName(roleName);
        }
        Map<Long, Person> peopleById = new LinkedHashMap<>();
        List<String> effectiveRoleNames = new ArrayList<>(List.of(roleName));
        effectiveRoleNames.addAll(inheritors);
        effectiveRoleNames.forEach(name -> personRepository.findByRolesName(name)
                .forEach(person -> peopleById.putIfAbsent(person.getId(), person)));
        return List.copyOf(peopleById.values());
    }
}
