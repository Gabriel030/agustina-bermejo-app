package com.red_escuela.backend.identity.usecase.staff;

import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.service.StaffLastAccessReader;
import com.red_escuela.backend.identity.specialist.StaffRoleAssignmentPolicy;
import com.red_escuela.backend.identity.repository.PersonSpecifications;
import com.red_escuela.backend.shared.UseCase;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

@UseCase
public class ListStaffService implements ListStaffUseCase {

    private final PersonRepository personRepository;
    private final StaffRoleAssignmentPolicy staffRoleAssignmentPolicy;
    private final StaffLastAccessReader staffLastAccessReader;

    public ListStaffService(PersonRepository personRepository, StaffRoleAssignmentPolicy staffRoleAssignmentPolicy,
                            StaffLastAccessReader staffLastAccessReader) {
        this.personRepository = personRepository;
        this.staffLastAccessReader = staffLastAccessReader;
        this.staffRoleAssignmentPolicy = staffRoleAssignmentPolicy;
    }

    @Override
    public List<StaffListItem> list(ListStaffCommand command) {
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

        List<StaffUseCaseResult> staff = personRepository.findAllWithRoles(spec, Sort.by("lastname", "name")).stream()
                .map(person -> new StaffUseCaseResult(person, staffRoleAssignmentPolicy.resolveStaffRoles(person)))
                .toList();
        List<Person> people = staff.stream().map(StaffUseCaseResult::person).toList();
        Map<Person, LocalDateTime> lastAccessByPerson = staffLastAccessReader.lastAccessByPerson(people);
        return staff.stream()
                .map(result -> new StaffListItem(result, lastAccessByPerson.get(result.person())))
                .toList();
    }
}
