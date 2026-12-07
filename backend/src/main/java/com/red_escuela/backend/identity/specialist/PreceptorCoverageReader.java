package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.entity.PreceptorCoveragePhase;
import com.red_escuela.backend.identity.dto.ListPreceptorCoveragesCommand;
import com.red_escuela.backend.identity.dto.PreceptorCoverageResult;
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

    public PreceptorCoverageReader(PreceptorCoverageRepository preceptorCoverageRepository,
                                   PreceptorCoverageTargetRepository preceptorCoverageTargetRepository,
                                   PersonRepository personRepository) {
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
        return coverages.stream().map(coverage -> {
            PreceptorCoverageTargetIds targets = PreceptorCoverageTargetIds.of(targetsByCoverage.getOrDefault(coverage.getId(), List.of()));
            PreceptorCoveragePhase phase = coverage.phaseOn(today);
            return new PreceptorCoverageResult(coverage, phase, nameOf(peopleById.get(coverage.getHolderPersonId())),
                    nameOf(peopleById.get(coverage.getReplacementPersonId())), targets.subjectSectionIds(),
                    targets.courseSectionIds(), targets.programCohortIds());
        }).toList();
    }

    private static String nameOf(Person person) {
        return person.getName() + " " + person.getLastname();
    }
}
