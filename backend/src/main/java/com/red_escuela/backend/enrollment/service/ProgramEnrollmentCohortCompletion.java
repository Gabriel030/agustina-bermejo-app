package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.academicstructure.api.ProgramCohortFinder;
import com.red_escuela.backend.academicstructure.api.ProgramCohortView;
import com.red_escuela.backend.academicstructure.entity.ProgramCohort;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentNotFoundException;
import com.red_escuela.backend.enrollment.dto.ProgramEnrollmentCohortSuggestionResponse;
import com.red_escuela.backend.enrollment.dto.ProgramEnrollmentResponse;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.exception.ProgramEnrollmentCohortAlreadySetException;
import com.red_escuela.backend.enrollment.exception.ProgramEnrollmentCohortSuggestionMissingException;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
public class ProgramEnrollmentCohortCompletion {

    private final ProgramEnrollmentRepository programEnrollmentRepository;
    private final ProgramCohortFinder programCohortFinder;

    public ProgramEnrollmentCohortCompletion(ProgramEnrollmentRepository programEnrollmentRepository, ProgramCohortFinder programCohortFinder) {
        this.programEnrollmentRepository = programEnrollmentRepository;
        this.programCohortFinder = programCohortFinder;
    }

    @Transactional(readOnly = true)
    public ProgramEnrollmentCohortSuggestionResponse suggest(Long programEnrollmentId) {
        ProgramEnrollment enrollment = findOrThrow(programEnrollmentId);
        if (enrollment.getProgramCohort() != null) {
            throw new ProgramEnrollmentCohortAlreadySetException(programEnrollmentId);
        }
        LocalDate date = enrollment.getEnrollmentDate().toLocalDate();
        String code = suggestedCohort(enrollment.getProgram().getId(), date).map(ProgramCohortView::code).orElse(null);
        return new ProgramEnrollmentCohortSuggestionResponse(code, date);
    }

    @Transactional
    public ProgramEnrollmentResponse complete(Long programEnrollmentId) {
        ProgramEnrollment enrollment = findOrThrow(programEnrollmentId);
        if (enrollment.getProgramCohort() != null) {
            throw new ProgramEnrollmentCohortAlreadySetException(programEnrollmentId);
        }
        ProgramCohortView suggested = suggestedCohort(enrollment.getProgram().getId(), enrollment.getEnrollmentDate().toLocalDate())
                .orElseThrow(() -> new ProgramEnrollmentCohortSuggestionMissingException(programEnrollmentId));
        ProgramCohort cohort = programCohortFinder.findOrThrow(suggested.id());
        enrollment.setProgramCohort(cohort);
        return ProgramEnrollmentResponse.from(programEnrollmentRepository.saveAndFlush(enrollment));
    }

    private Optional<ProgramCohortView> suggestedCohort(Long programId, LocalDate date) {
        List<ProgramCohortView> cohorts = programCohortFinder.findViewsByProgramId(programId);
        Optional<ProgramCohortView> inWindow = cohorts.stream()
                .filter(cohort -> !date.isBefore(cohort.admissionStart()) && !date.isAfter(cohort.admissionEnd()))
                .max(Comparator.comparing(ProgramCohortView::admissionStart));
        if (inWindow.isPresent()) {
            return inWindow;
        }
        return cohorts.stream()
                .filter(cohort -> !cohort.admissionStart().isAfter(date))
                .max(Comparator.comparing(ProgramCohortView::admissionStart));
    }

    private ProgramEnrollment findOrThrow(Long id) {
        return programEnrollmentRepository.findById(id).orElseThrow(() -> new ProgramEnrollmentNotFoundException(id));
    }
}
