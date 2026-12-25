package com.red_escuela.backend.organization.specialist;

import com.red_escuela.backend.organization.entity.PersonSupervisor;
import com.red_escuela.backend.organization.exception.InvalidSupervisionException;
import com.red_escuela.backend.organization.repository.PersonSupervisorRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Component
public class SupervisorAssigner {

    static final int MAX_LEVELS = 4;

    private final PersonSupervisorRepository personSupervisorRepository;

    public SupervisorAssigner(PersonSupervisorRepository personSupervisorRepository) {
        this.personSupervisorRepository = personSupervisorRepository;
    }

    @Transactional
    public void assign(Long personId, Long supervisorId, Long assignedBy) {
        if (personId.equals(supervisorId)) {
            throw InvalidSupervisionException.selfSupervision(personId);
        }
        List<Long> supervisorChain = chainAbove(supervisorId);
        if (supervisorChain.contains(personId)) {
            throw InvalidSupervisionException.cycle(personId, supervisorId);
        }
        int levelsAbove = 1 + supervisorChain.size();
        int levelsBelow = heightBelow(personId);
        if (levelsAbove + 1 + levelsBelow > MAX_LEVELS) {
            throw InvalidSupervisionException.tooDeep(MAX_LEVELS);
        }
        PersonSupervisor link = personSupervisorRepository.findById(personId)
                .map(existing -> reassign(existing, supervisorId, assignedBy))
                .orElseGet(() -> PersonSupervisor.reportingTo(personId, supervisorId, assignedBy));
        personSupervisorRepository.save(link);
    }

    @Transactional
    public void clear(Long personId, Long assignedBy) {
        PersonSupervisor link = personSupervisorRepository.findById(personId)
                .orElseGet(() -> PersonSupervisor.withoutSupervisor(personId, assignedBy));
        link.dependOnTheAdministrator(assignedBy);
        personSupervisorRepository.save(link);
    }

    private PersonSupervisor reassign(PersonSupervisor existing, Long supervisorId, Long assignedBy) {
        existing.reportTo(supervisorId, assignedBy);
        return existing;
    }

    private List<Long> chainAbove(Long personId) {
        List<Long> chain = new ArrayList<>();
        Optional<Long> next = supervisorOf(personId);
        while (next.isPresent() && chain.size() <= MAX_LEVELS) {
            chain.add(next.get());
            next = supervisorOf(next.get());
        }
        return chain;
    }

    private Optional<Long> supervisorOf(Long personId) {
        return personSupervisorRepository.findById(personId).map(PersonSupervisor::getSupervisorId);
    }

    private int heightBelow(Long personId) {
        List<Long> level = directReports(List.of(personId));
        int height = 0;
        while (!level.isEmpty() && height <= MAX_LEVELS) {
            height++;
            level = directReports(level);
        }
        return height;
    }

    private List<Long> directReports(List<Long> supervisorIds) {
        return supervisorIds.stream()
                .flatMap(supervisorId -> personSupervisorRepository.findBySupervisorId(supervisorId).stream())
                .map(PersonSupervisor::getPersonId)
                .toList();
    }
}
