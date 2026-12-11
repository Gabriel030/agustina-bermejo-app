package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.shared.permission.RoleInheritance;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class PersonRecipientFinder {
    private final PersonRepository personRepository;

    public PersonRecipientFinder(PersonRepository personRepository) {
        this.personRepository = personRepository;
    }

    @Transactional(readOnly = true)
    public List<Person> findByExactRoleName(String roleName) {
        return List.copyOf(personRepository.findByRolesNameIn(List.of(roleName)).stream()
                .collect(Collectors.toMap(Person::getId, Function.identity(), (first, second) -> first))
                .values());
    }

    @Transactional(readOnly = true)
    public List<Person> findByRoleName(String roleName) {
        List<String> effectiveRoleNames = new ArrayList<>(List.of(roleName));
        effectiveRoleNames.addAll(RoleInheritance.inheritors(roleName));
        List<Person> people = personRepository.findByRolesNameIn(effectiveRoleNames);
        return List.copyOf(people.stream()
                .collect(Collectors.toMap(Person::getId, Function.identity(), (first, second) -> first))
                .values());
    }
}
