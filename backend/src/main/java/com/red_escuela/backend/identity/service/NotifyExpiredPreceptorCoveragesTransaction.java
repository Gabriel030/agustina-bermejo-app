package com.red_escuela.backend.identity.service;

import com.red_escuela.backend.identity.entity.PreceptorCoverageStatus;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.PreceptorCoverage;
import com.red_escuela.backend.identity.events.PreceptorCoverageExpiredEvent;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.repository.PreceptorCoverageRepository;
import com.red_escuela.backend.identity.repository.PreceptorCoverageTargetRepository;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class NotifyExpiredPreceptorCoveragesTransaction {

    private final PreceptorCoverageRepository preceptorCoverageRepository;
    private final PreceptorCoverageTargetRepository preceptorCoverageTargetRepository;
    private final PersonRepository personRepository;
    private final ApplicationEventPublisher eventPublisher;

    public NotifyExpiredPreceptorCoveragesTransaction(PreceptorCoverageRepository preceptorCoverageRepository,
                                                      PreceptorCoverageTargetRepository preceptorCoverageTargetRepository,
                                                      PersonRepository personRepository,
                                                      ApplicationEventPublisher eventPublisher) {
        this.preceptorCoverageRepository = preceptorCoverageRepository;
        this.preceptorCoverageTargetRepository = preceptorCoverageTargetRepository;
        this.personRepository = personRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public int notifyExpiredCoverages() {
        LocalDate today = ApplicationTime.today();
        List<PreceptorCoverage> expired = preceptorCoverageRepository
                .findByStatusAndEndsOnLessThanAndExpiryNotifiedAtIsNullOrderByIdAsc(PreceptorCoverageStatus.ACTIVE, today);
        Map<Long, Person> peopleById = personRepository.findAllById(expired.stream()
                        .flatMap(coverage -> Stream.of(coverage.getHolderPersonId(), coverage.getReplacementPersonId())).distinct().toList())
                .stream().collect(Collectors.toMap(Person::getId, Function.identity()));
        Map<Long, Long> targetCounts = preceptorCoverageTargetRepository
                .findByCoverageIdInOrderByIdAsc(expired.stream().map(PreceptorCoverage::getId).toList()).stream()
                .collect(Collectors.groupingBy(target -> target.getCoverageId(), Collectors.counting()));
        for (PreceptorCoverage coverage : expired) {
            coverage.setExpiryNotifiedAt(ApplicationTime.now());
            eventPublisher.publishEvent(PreceptorCoverageExpiredEvent.of(coverage.getId(), coverage.getHolderPersonId(),
                    nameOf(peopleById.get(coverage.getHolderPersonId())), nameOf(peopleById.get(coverage.getReplacementPersonId())),
                    coverage.getEndsOn(), targetCounts.getOrDefault(coverage.getId(), 0L).intValue()));
        }
        preceptorCoverageRepository.saveAll(expired);
        return expired.size();
    }

    private static String nameOf(Person person) {
        return person.getName() + " " + person.getLastname();
    }
}
