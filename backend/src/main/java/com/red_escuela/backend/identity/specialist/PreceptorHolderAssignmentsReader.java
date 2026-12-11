package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.api.PreceptorCoverageTargetDescription;
import com.red_escuela.backend.identity.api.PreceptorCoverageTargetPort;
import com.red_escuela.backend.identity.dto.PreceptorCoverageTargetSummary;
import com.red_escuela.backend.identity.dto.PreceptorHolderAssignmentsResponse;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.PreceptorAssignment;
import com.red_escuela.backend.identity.events.PreceptorTargetKind;
import com.red_escuela.backend.identity.exception.PreceptorCoverageHolderNotActiveException;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.repository.PreceptorAssignmentRepository;
import com.red_escuela.backend.shared.domain.StatusType;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

@Component
@Transactional(readOnly = true)
public class PreceptorHolderAssignmentsReader {

    private final PersonRepository personRepository;
    private final PreceptorAssignmentRepository preceptorAssignmentRepository;
    private final PreceptorCoverageTargetPort preceptorCoverageTargetPort;

    public PreceptorHolderAssignmentsReader(PersonRepository personRepository,
                                            PreceptorAssignmentRepository preceptorAssignmentRepository,
                                            PreceptorCoverageTargetPort preceptorCoverageTargetPort) {
        this.personRepository = personRepository;
        this.preceptorAssignmentRepository = preceptorAssignmentRepository;
        this.preceptorCoverageTargetPort = preceptorCoverageTargetPort;
    }

    public PreceptorHolderAssignmentsResponse read(Long holderPersonId) {
        Optional<Person> holder = personRepository.findById(holderPersonId);
        if (holder.isEmpty()) {
            return new PreceptorHolderAssignmentsResponse(List.of(), List.of(), List.of());
        }
        if (holder.get().getStatus() != StatusType.ACTIVE) {
            throw new PreceptorCoverageHolderNotActiveException();
        }
        List<PreceptorAssignment> assignments = preceptorAssignmentRepository.findByPersonId(holderPersonId);
        return new PreceptorHolderAssignmentsResponse(
                summaries(PreceptorTargetKind.SUBJECT_SECTION, assignments, PreceptorAssignment::getSubjectSectionId),
                summaries(PreceptorTargetKind.COURSE_SECTION, assignments, PreceptorAssignment::getCourseSectionId),
                summaries(PreceptorTargetKind.PROGRAM_COHORT, assignments, PreceptorAssignment::getProgramCohortId));
    }

    private List<PreceptorCoverageTargetSummary> summaries(PreceptorTargetKind kind, List<PreceptorAssignment> assignments,
                                                           Function<PreceptorAssignment, Long> idOf) {
        List<Long> ids = assignments.stream().map(idOf).filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return List.of();
        }
        Map<Long, PreceptorCoverageTargetDescription> descriptions = preceptorCoverageTargetPort.describe(kind, ids);
        return ids.stream()
                .map(id -> new PreceptorCoverageTargetSummary(id,
                        descriptions.containsKey(id) ? descriptions.get(id).name() : "Sin nombre",
                        descriptions.containsKey(id) ? descriptions.get(id).context() : null,
                        descriptions.containsKey(id) ? descriptions.get(id).code() : null))
                .sorted(Comparator.comparing(PreceptorCoverageTargetSummary::name, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(PreceptorCoverageTargetSummary::id))
                .toList();
    }
}
