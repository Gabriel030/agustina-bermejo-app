package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.PersonPermissionEffect;
import com.red_escuela.backend.identity.repository.PersonPermissionExtensionRepository;
import com.red_escuela.backend.identity.repository.PersonPermissionExtensionRepository.InForceHolderRow;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.shared.permission.PermissionSnapshot;
import com.red_escuela.backend.shared.permission.PermissionSnapshotCache;
import com.red_escuela.backend.shared.permission.PersonPermissionSnapshotCache;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Component
public class PersonRecipientFinder {
    private final PersonRepository personRepository;
    private final PermissionSnapshotCache permissionSnapshotCache;
    private final PersonPermissionExtensionRepository extensionRepository;
    private final PersonPermissionSnapshotCache extensionCache;

    public PersonRecipientFinder(PersonRepository personRepository, PermissionSnapshotCache permissionSnapshotCache,
                                 PersonPermissionExtensionRepository extensionRepository,
                                 PersonPermissionSnapshotCache extensionCache) {
        this.personRepository = personRepository;
        this.permissionSnapshotCache = permissionSnapshotCache;
        this.extensionRepository = extensionRepository;
        this.extensionCache = extensionCache;
    }

    @Transactional(readOnly = true)
    public List<Person> findByRoleName(String roleName) {
        return List.copyOf(personRepository.findByRolesNameIn(List.of(roleName)).stream()
                .collect(Collectors.toMap(Person::getId, Function.identity(), (first, second) -> first))
                .values());
    }

    @Transactional(readOnly = true)
    public List<Person> findByExactRoleName(String roleName) {
        return findByRoleName(roleName);
    }

    @Transactional(readOnly = true)
    public List<Person> findByPermission(String permission) {
        PermissionSnapshot snapshot = permissionSnapshotCache.current();
        List<String> grantedRoleNames = snapshot.permissionsByRole().keySet().stream()
                .filter(roleName -> snapshot.grants(roleName, permission))
                .toList();
        if (!extensionCache.isEnabled()) {
            return distinctById(grantedRoleNames.stream().flatMap(roleName -> findByRoleName(roleName).stream()));
        }
        LocalDateTime now = ApplicationTime.now();
        Set<InForceHolderRow> reduced = Set.copyOf(
                extensionRepository.findInForceHoldersByPermission(permission, PersonPermissionEffect.REDUCED, now));
        List<Person> grantedByRole = grantedRoleNames.stream()
                .flatMap(roleName -> findByRoleName(roleName).stream()
                        .filter(person -> !reduced.contains(new InForceHolderRow(person.getId(), roleName))))
                .toList();
        List<Long> addedPersonIds = extensionRepository
                .findInForceHoldersByPermission(permission, PersonPermissionEffect.ADDED, now).stream()
                .map(InForceHolderRow::personId)
                .distinct()
                .toList();
        List<Person> grantedByExtension = personRepository.findAllById(addedPersonIds);
        return distinctById(Stream.concat(grantedByRole.stream(), grantedByExtension.stream()));
    }

    private List<Person> distinctById(Stream<Person> persons) {
        Map<Long, Person> personById = persons
                .collect(Collectors.toMap(Person::getId, Function.identity(), (first, second) -> first));
        return List.copyOf(personById.values());
    }

    @Transactional(readOnly = true)
    public Optional<Person> findById(Long personId) {
        return personRepository.findById(personId);
    }
}
