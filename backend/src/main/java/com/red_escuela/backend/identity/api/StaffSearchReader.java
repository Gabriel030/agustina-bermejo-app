package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.repository.PersonSpecifications;
import com.red_escuela.backend.shared.domain.StatusType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import java.util.Set;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(readOnly = true)
public class StaffSearchReader {

    private final PersonRepository personRepository;
    private static final Set<String> STAFF_ROLES = Set.of("DOCENTE", "PRECEPTOR", "ADMINISTRATIVO", "SUBDIRECTOR");

    private final RoleManagementFinder roleManagementFinder;

    public StaffSearchReader(PersonRepository personRepository, RoleManagementFinder roleManagementFinder) {
        this.personRepository = personRepository;
        this.roleManagementFinder = roleManagementFinder;
    }

    public StaffSearchPage search(String query, int limit) {
        Specification<Person> spec = Specification
                .where(PersonSpecifications.withRoleIn(visibleRolesForCurrentActor()))
                .and(PersonSpecifications.withStatus(StatusType.ACTIVE))
                .and(PersonSpecifications.withEveryTerm(query));
        Page<Person> page = personRepository.findAll(spec, PageRequest.of(0, limit, Sort.by("lastname", "name").and(Sort.by("id"))));
        return new StaffSearchPage(page.getContent().stream()
                .map(person -> new StaffSearchHit(person.getId(), person.getName(), person.getLastname(),
                        staffRoleOf(person)))
                .toList(), page.getTotalElements());
    }

    private Set<String> visibleRolesForCurrentActor() {
        Long actorId = Long.valueOf(SecurityContextHolder.getContext().getAuthentication().getName());
        Person actor = personRepository.findById(actorId).orElseThrow();
        return roleManagementFinder.visibleRoleNames(actor.getRoles().stream().map(Role::getName).toList());
    }

    private String staffRoleOf(Person person) {
        return person.getRoles().stream().map(Role::getName).filter(STAFF_ROLES::contains).findFirst().orElse(null);
    }
}
