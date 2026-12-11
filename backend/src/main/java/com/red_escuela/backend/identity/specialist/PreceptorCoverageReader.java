package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.entity.PreceptorCoveragePhase;
import com.red_escuela.backend.identity.dto.ListPreceptorCoveragesCommand;
import com.red_escuela.backend.identity.api.PreceptorCoverageTargetDescription;
import com.red_escuela.backend.identity.api.PreceptorCoverageTargetPort;
import com.red_escuela.backend.identity.dto.PreceptorCoverageResult;
import com.red_escuela.backend.identity.dto.PreceptorCoverageTargetSummary;
import com.red_escuela.backend.identity.events.PreceptorTargetKind;
import com.red_escuela.backend.identity.dto.PreceptorCoverageTargetIds;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.PreceptorCoverage;
import com.red_escuela.backend.identity.entity.PreceptorCoverageTarget;
import com.red_escuela.backend.identity.exception.PreceptorCoverageNotFoundException;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.repository.PreceptorCoverageRepository;
import com.red_escuela.backend.identity.repository.PreceptorCoverageTargetRepository;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@Transactional(readOnly = true)
public class PreceptorCoverageReader {

    private final PreceptorCoverageRepository preceptorCoverageRepository;
    private final PreceptorCoverageTargetRepository preceptorCoverageTargetRepository;
    private final PersonRepository personRepository;
    private final PreceptorCoverageTargetPort preceptorCoverageTargetPort;

    public PreceptorCoverageReader(PreceptorCoverageRepository preceptorCoverageRepository,
                                   PreceptorCoverageTargetRepository preceptorCoverageTargetRepository,
                                   PersonRepository personRepository,
                                   PreceptorCoverageTargetPort preceptorCoverageTargetPort) {
        this.preceptorCoverageTargetPort = preceptorCoverageTargetPort;
        this.preceptorCoverageRepository = preceptorCoverageRepository;
        this.preceptorCoverageTargetRepository = preceptorCoverageTargetRepository;
        this.personRepository = personRepository;
    }

    public PreceptorCoverageResult read(Long coverageId) {
        PreceptorCoverage coverage = preceptorCoverageRepository.findById(coverageId)
                .orElseThrow(() -> new PreceptorCoverageNotFoundException(coverageId));
        return resolve(List.of(coverage)).get(0);
    }

    public List<PreceptorCoverageResult> list(ListPreceptorCoveragesCommand command) {
        LocalDate today = ApplicationTime.today();
        List<PreceptorCoverage> coverages = preceptorCoverageRepository.findAllByOrderByStartsOnDescIdDesc().stream()
                .filter(coverage -> command.phase() == null || coverage.phaseOn(today) == command.phase())
                .filter(coverage -> command.holderPersonId() == null || coverage.getHolderPersonId().equals(command.holderPersonId()))
                .filter(coverage -> command.replacementPersonId() == null || coverage.getReplacementPersonId().equals(command.replacementPersonId()))
                .toList();
        return resolve(coverages);
    }

    private List<PreceptorCoverageResult> resolve(List<PreceptorCoverage> coverages) {
        LocalDate today = ApplicationTime.today();
        Map<Long, Person> peopleById = personRepository
                .findAllById(coverages.stream().flatMap(coverage -> java.util.stream.Stream.of(coverage.getHolderPersonId(), coverage.getReplacementPersonId())).distinct().toList())
                .stream().collect(Collectors.toMap(Person::getId, Function.identity()));
        Map<Long, List<PreceptorCoverageTarget>> targetsByCoverage = preceptorCoverageTargetRepository
                .findByCoverageIdInOrderByIdAsc(coverages.stream().map(PreceptorCoverage::getId).toList()).stream()
                .collect(Collectors.groupingBy(PreceptorCoverageTarget::getCoverageId));
        Map<Long, PreceptorCoverageTargetDescription> subjectDescriptions = describe(PreceptorTargetKind.SUBJECT_SECTION,
                targetsByCoverage, PreceptorCoverageTarget::getSubjectSectionId);
        Map<Long, PreceptorCoverageTargetDescription> courseDescriptions = describe(PreceptorTargetKind.COURSE_SECTION,
                targetsByCoverage, PreceptorCoverageTarget::getCourseSectionId);
        Map<Long, PreceptorCoverageTargetDescription> cohortDescriptions = describe(PreceptorTargetKind.PROGRAM_COHORT,
                targetsByCoverage, PreceptorCoverageTarget::getProgramCohortId);
        return coverages.stream().map(coverage -> {
            PreceptorCoverageTargetIds targets = PreceptorCoverageTargetIds.of(targetsByCoverage.getOrDefault(coverage.getId(), List.of()));
            PreceptorCoveragePhase phase = coverage.phaseOn(today);
            return new PreceptorCoverageResult(coverage, phase, nameOf(peopleById.get(coverage.getHolderPersonId())),
                    nameOf(peopleById.get(coverage.getReplacementPersonId())), targets.subjectSectionIds(),
                    targets.courseSectionIds(), targets.programCohortIds(),
                    summaries(targets.subjectSectionIds(), subjectDescriptions),
                    summaries(targets.courseSectionIds(), courseDescriptions),
                    summaries(targets.programCohortIds(), cohortDescriptions));
        }).toList();
    }

    private Map<Long, PreceptorCoverageTargetDescription> describe(PreceptorTargetKind kind,
                                                                   Map<Long, List<PreceptorCoverageTarget>> targetsByCoverage,
                                                                   Function<PreceptorCoverageTarget, Long> idOf) {
        List<Long> ids = targetsByCoverage.values().stream().flatMap(List::stream).map(idOf)
                .filter(java.util.Objects::nonNull).distinct().toList();
        return ids.isEmpty() ? Map.of() : preceptorCoverageTargetPort.describe(kind, ids);
    }

    private static List<PreceptorCoverageTargetSummary> summaries(List<Long> ids, Map<Long, PreceptorCoverageTargetDescription> descriptions) {
        return ids.stream().map(id -> {
            PreceptorCoverageTargetDescription description = descriptions.get(id);
            return new PreceptorCoverageTargetSummary(id, description == null ? "Sin nombre" : description.name(),
                    description == null ? null : description.context(), description == null ? null : description.code());
        }).toList();
    }

    private static String nameOf(Person person) {
        return person.getName() + " " + person.getLastname();
    }
}
