package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.shared.permission.PermissionSnapshot;
import com.red_escuela.backend.shared.permission.PermissionSnapshotCache;
import com.red_escuela.backend.shared.permission.RoleInheritance;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class PersonRecipientFinder {
    private final PersonRepository personRepository;
    private final PermissionSnapshotCache permissionSnapshotCache;

    public PersonRecipientFinder(PersonRepository personRepository, PermissionSnapshotCache permissionSnapshotCache) {
        this.personRepository = personRepository;
        this.permissionSnapshotCache = permissionSnapshotCache;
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

    @Transactional(readOnly = true)
    public List<Person> findByPermission(String permission) {
        PermissionSnapshot snapshot = permissionSnapshotCache.current();
        List<String> grantedRoleNames = snapshot.permissionsByRole().keySet().stream()
                .filter(roleName -> snapshot.grants(roleName, permission))
                .toList();
        return grantedRoleNames.stream()
                .flatMap(roleName -> findByRoleName(roleName).stream())
                .collect(Collectors.toMap(Person::getId, Function.identity(), (first, second) -> first))
                .values().stream().toList();
    }

    @Transactional(readOnly = true)
    public Optional<Person> findById(Long personId) {
        return personRepository.findById(personId);
    }
}
