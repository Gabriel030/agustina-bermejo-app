package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.domain.CohortIntake;
import com.red_escuela.backend.academicstructure.entity.ProgramCohort;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.academicstructure.repository.ProgramCohortRepository;
import com.red_escuela.backend.academicstructure.repository.TermRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

@Service
public class ProgramCohortCodeGenerator {

    private final ProgramCohortRepository programCohortRepository;
    private final TermRepository termRepository;

    public ProgramCohortCodeGenerator(ProgramCohortRepository programCohortRepository, TermRepository termRepository) {
        this.programCohortRepository = programCohortRepository;
        this.termRepository = termRepository;
    }

    public String generate(Long programId, Long termId, CohortIntake intake, LocalDate cursadaStart) {
        int year = termRepository.findById(termId).map(Term::getYear).orElse(cursadaStart.getYear());
        String base = ProgramCohort.baseCode(year, intake);
        String candidate = base;
        int sequence = 1;
        while (programCohortRepository.existsByProgramIdAndCode(programId, candidate)) {
            sequence++;
            candidate = base + "-" + sequence;
        }
        return candidate;
    }

}
