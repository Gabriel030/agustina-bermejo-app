package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.academicstructure.repository.ProgramRepository;
import com.red_escuela.backend.academicstructure.repository.SubjectRepository;
import com.red_escuela.backend.academicstructure.repository.TermRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@Transactional(readOnly = true)
public class AcademicOfferingFinder {

    private final ProgramRepository programRepository;
    private final SubjectRepository subjectRepository;
    private final TermRepository termRepository;

    public AcademicOfferingFinder(ProgramRepository programRepository, SubjectRepository subjectRepository,
                                  TermRepository termRepository) {
        this.programRepository = programRepository;
        this.subjectRepository = subjectRepository;
        this.termRepository = termRepository;
    }

    public Map<Long, String> findProgramNames(Collection<Long> programIds) {
        if (programIds.isEmpty()) {
            return Map.of();
        }
        return programRepository.findAllById(programIds).stream()
                .collect(Collectors.toMap(Program::getId, Program::getName));
    }

    public SubjectRef findSubject(Long subjectId) {
        Subject subject = subjectRepository.findById(subjectId).orElseThrow(() -> new SubjectNotFoundException(subjectId));
        return new SubjectRef(subject.getId(), subject.getName());
    }

    public TermRef findTerm(Long termId) {
        return termRefOf(termRepository.findById(termId).orElseThrow(() -> new TermNotFoundException(termId)));
    }

    public List<TermRef> findTermsOfProgram(Long programId) {
        return termRepository.findTermsOfProgram(programId).stream().map(this::termRefOf).toList();
    }

    private TermRef termRefOf(Term term) {
        return new TermRef(term.getId(), term.getType(), term.getStartDate(), term.getEndDate(),
                term.getEnrollmentStart(), term.getEnrollmentEnd());
    }
}
