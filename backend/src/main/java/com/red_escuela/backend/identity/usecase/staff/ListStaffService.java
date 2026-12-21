package com.red_escuela.backend.identity.usecase.staff;

import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.repository.PersonLastSession;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.repository.RefreshTokenRepository;
import com.red_escuela.backend.identity.specialist.StaffRoleAssignmentPolicy;
import com.red_escuela.backend.identity.repository.PersonSpecifications;
import com.red_escuela.backend.shared.UseCase;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@UseCase
public class ListStaffService implements ListStaffUseCase {

    private final PersonRepository personRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final StaffRoleAssignmentPolicy staffRoleAssignmentPolicy;

    public ListStaffService(PersonRepository personRepository, RefreshTokenRepository refreshTokenRepository,
                            StaffRoleAssignmentPolicy staffRoleAssignmentPolicy) {
        this.personRepository = personRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.staffRoleAssignmentPolicy = staffRoleAssignmentPolicy;
    }

    @Override
    public List<StaffUseCaseResult> list(ListStaffCommand command) {
        Set<String> visibleRoles = staffRoleAssignmentPolicy.visibleRolesForCurrentActor();

        if (command.roleFilter() != null && !command.roleFilter().isBlank()) {
            visibleRoles = visibleRoles.contains(command.roleFilter())
                    ? Set.of(command.roleFilter())
                    : Set.of();
        }

        StatusType effectiveStatus = command.status() != null ? command.status() : StatusType.ACTIVE;

        Specification<Person> spec = Specification
                .where(PersonSpecifications.withRoleIn(visibleRoles))
                .and(PersonSpecifications.withStatus(effectiveStatus))
                .and(PersonSpecifications.withSearch(command.search()));

        List<Person> people = personRepository.findAllWithRoles(spec, Sort.by("lastname", "name"));
        Map<Long, LocalDateTime> lastAccessByPersonId = lastAccessByPersonId(people);

        return people.stream()
                .map(person -> new StaffUseCaseResult(person, staffRoleAssignmentPolicy.resolveStaffRole(person),
                        lastAccessByPersonId.get(person.getId())))
                .toList();
    }

    private Map<Long, LocalDateTime> lastAccessByPersonId(List<Person> people) {
        if (people.isEmpty()) {
            return Map.of();
        }
        List<Long> personIds = people.stream().map(Person::getId).toList();
        return refreshTokenRepository.findLastSessionByPersonIdIn(personIds).stream()
                .collect(Collectors.toMap(PersonLastSession::getPersonId, PersonLastSession::getLastSessionAt));
    }
}
