package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.api.PreceptorCoverageTargetDescription;
import com.red_escuela.backend.identity.api.PreceptorCoverageTargetPort;
import com.red_escuela.backend.identity.api.StaffSectionLink;
import com.red_escuela.backend.identity.api.StaffSectionsPort;
import com.red_escuela.backend.identity.dto.StaffSectionAssignmentRole;
import com.red_escuela.backend.identity.dto.StaffSectionResponse;
import com.red_escuela.backend.identity.dto.StaffSectionsResponse;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.PreceptorAssignment;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.events.PreceptorTargetKind;
import com.red_escuela.backend.identity.exception.PersonNotFoundException;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.repository.PreceptorAssignmentRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class StaffSectionsReader {

    private static final Comparator<StaffSectionResponse> BY_NAME = Comparator
            .comparing(StaffSectionResponse::name, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(StaffSectionResponse::role)
            .thenComparing(StaffSectionResponse::targetId);

    private final PersonRepository personRepository;
    private final PreceptorAssignmentRepository preceptorAssignmentRepository;
    private final StaffRoleAssignmentPolicy staffRoleAssignmentPolicy;
    private final PreceptorCoverageTargetPort preceptorCoverageTargetPort;
    private final StaffSectionsPort staffSectionsPort;

    public StaffSectionsReader(PersonRepository personRepository,
                               PreceptorAssignmentRepository preceptorAssignmentRepository,
                               StaffRoleAssignmentPolicy staffRoleAssignmentPolicy,
                               PreceptorCoverageTargetPort preceptorCoverageTargetPort,
                               StaffSectionsPort staffSectionsPort) {
        this.personRepository = personRepository;
        this.preceptorAssignmentRepository = preceptorAssignmentRepository;
        this.staffRoleAssignmentPolicy = staffRoleAssignmentPolicy;
        this.preceptorCoverageTargetPort = preceptorCoverageTargetPort;
        this.staffSectionsPort = staffSectionsPort;
    }

    @Transactional(readOnly = true)
    public StaffSectionsResponse read(Long personId) {
        requireVisibleStaff(personId);
        List<StaffSectionLink> teaching = staffSectionsPort.findTeachingSections(personId);
        List<StaffSectionLink> preceptorships = preceptorships(personId);
        List<StaffSectionResponse> current = new ArrayList<>();
        List<StaffSectionResponse> past = new ArrayList<>();
        describe(StaffSectionAssignmentRole.TEACHER, teaching, current, past);
        describe(StaffSectionAssignmentRole.PRECEPTOR, preceptorships, current, past);
        current.sort(BY_NAME);
        past.sort(BY_NAME);
        return new StaffSectionsResponse(current, past);
    }

    private void requireVisibleStaff(Long personId) {
        Person person = personRepository.findById(personId)
                .orElseThrow(() -> new PersonNotFoundException(personId));
        Set<String> visibleRoles = staffRoleAssignmentPolicy.visibleRolesForCurrentActor();
        if (person.getRoles().stream().map(Role::getName).noneMatch(visibleRoles::contains)) {
            throw new PersonNotFoundException(personId);
        }
    }

    private List<StaffSectionLink> preceptorships(Long personId) {
        List<PreceptorAssignment> assignments = preceptorAssignmentRepository.findByPersonId(personId);
        List<StaffSectionLink> links = new ArrayList<>();
        links.addAll(links(PreceptorTargetKind.SUBJECT_SECTION, assignments, PreceptorAssignment::getSubjectSectionId));
        links.addAll(links(PreceptorTargetKind.COURSE_SECTION, assignments, PreceptorAssignment::getCourseSectionId));
        links.addAll(links(PreceptorTargetKind.PROGRAM_COHORT, assignments, PreceptorAssignment::getProgramCohortId));
        links.addAll(links(PreceptorTargetKind.COURSE, assignments, PreceptorAssignment::getCourseId));
        return links;
    }

    private List<StaffSectionLink> links(PreceptorTargetKind kind, List<PreceptorAssignment> assignments,
                                         Function<PreceptorAssignment, Long> idOf) {
        List<Long> ids = assignments.stream().map(idOf).filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return List.of();
        }
        Set<Long> ended = staffSectionsPort.findEndedTargetIds(kind, ids);
        return ids.stream().map(id -> new StaffSectionLink(kind, id, !ended.contains(id))).toList();
    }

    private void describe(StaffSectionAssignmentRole role, List<StaffSectionLink> links,
                          List<StaffSectionResponse> current, List<StaffSectionResponse> past) {
        Map<PreceptorTargetKind, List<StaffSectionLink>> byKind = links.stream()
                .collect(Collectors.groupingBy(StaffSectionLink::kind));
        byKind.forEach((kind, ofKind) -> {
            Map<Long, PreceptorCoverageTargetDescription> descriptions = preceptorCoverageTargetPort
                    .describe(kind, ofKind.stream().map(StaffSectionLink::targetId).toList());
            for (StaffSectionLink link : ofKind) {
                PreceptorCoverageTargetDescription description = descriptions.getOrDefault(link.targetId(),
                        new PreceptorCoverageTargetDescription("Sin nombre", null));
                (link.current() ? current : past).add(new StaffSectionResponse(role, kind, link.targetId(),
                        description.name(), description.context(), description.code()));
            }
        });
    }
}
