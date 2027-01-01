package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.api.TermNotFoundException;
import com.red_escuela.backend.academicstructure.dto.AcademicOfferingCycleResponse;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycle;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.exception.CycleAlreadyInProgressException;
import com.red_escuela.backend.academicstructure.exception.IdenticalCourseEditionDraftException;
import com.red_escuela.backend.academicstructure.exception.CycleHasSectionsException;
import com.red_escuela.backend.academicstructure.exception.CycleNotEditableException;
import com.red_escuela.backend.academicstructure.exception.CycleNotFoundException;
import com.red_escuela.backend.academicstructure.repository.AcademicOfferingCycleRepository;
import com.red_escuela.backend.academicstructure.repository.CourseSubjectSectionRepository;
import com.red_escuela.backend.academicstructure.repository.SubjectSectionRepository;
import com.red_escuela.backend.academicstructure.repository.TermRepository;
import com.red_escuela.backend.academicstructure.api.CourseEditionRemovalPort;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AcademicOfferingCycleEditor {

    private final AcademicOfferingCycleRepository cycleRepository;
    private final SubjectSectionRepository subjectSectionRepository;
    private final CourseSubjectSectionRepository courseSectionRepository;
    private final TermRepository termRepository;
    private final HolidayYearGuard holidayYearGuard;
    private final TermOfferingGuard termOfferingGuard;
    private final List<CourseEditionRemovalPort> removalGuards;

    public AcademicOfferingCycleEditor(AcademicOfferingCycleRepository cycleRepository,
                                       SubjectSectionRepository subjectSectionRepository,
                                       CourseSubjectSectionRepository courseSectionRepository,
                                       TermRepository termRepository, HolidayYearGuard holidayYearGuard,
                                       TermOfferingGuard termOfferingGuard,
                                       List<CourseEditionRemovalPort> removalGuards) {
        this.removalGuards = removalGuards;
        this.cycleRepository = cycleRepository;
        this.subjectSectionRepository = subjectSectionRepository;
        this.courseSectionRepository = courseSectionRepository;
        this.termRepository = termRepository;
        this.holidayYearGuard = holidayYearGuard;
        this.termOfferingGuard = termOfferingGuard;
    }

    @Transactional
    public AcademicOfferingCycleResponse changeTerm(Long cycleId, Long termId) {
        AcademicOfferingCycle cycle = lockDraftWithoutSections(cycleId);
        var term = termRepository.findById(termId).orElseThrow(() -> new TermNotFoundException(termId));
        termOfferingGuard.requireTermOpenForOffering(term);
        holidayYearGuard.ensureHolidaysLoadedForTerm(term);
        requireNoOtherCycleInTerm(cycle, termId);
        cycle.setTerm(term);
        try {
            return AcademicOfferingCycleResponse.from(cycleRepository.saveAndFlush(cycle), 0L);
        } catch (DataIntegrityViolationException violation) {
            if (cycle.getProgram() == null) {
                throw new IdenticalCourseEditionDraftException();
            }
            throw new CycleAlreadyInProgressException();
        }
    }

    @Transactional
    public void delete(Long cycleId) {
        AcademicOfferingCycle cycle = lockDraftWithoutSections(cycleId);
        removalGuards.forEach(guard -> guard.requireRemovableCourseEdition(cycle.getId()));
        cycleRepository.delete(cycle);
    }

    private AcademicOfferingCycle lockDraftWithoutSections(Long cycleId) {
        AcademicOfferingCycle cycle = cycleRepository.findByIdForUpdate(cycleId)
                .orElseThrow(() -> new CycleNotFoundException(cycleId));
        if (cycle.getStatus() != AcademicOfferingCycleStatus.DRAFT) {
            throw new CycleNotEditableException(cycleId, cycle.getStatus());
        }
        boolean hasSections = !subjectSectionRepository.findByAcademicOfferingCycleId(cycleId).isEmpty()
                || !courseSectionRepository.findByAcademicOfferingCycleId(cycleId).isEmpty();
        if (hasSections) {
            throw new CycleHasSectionsException(cycleId);
        }
        return cycle;
    }

    private void requireNoOtherCycleInTerm(AcademicOfferingCycle cycle, Long termId) {
        if (cycle.getProgram() == null) {
            return;
        }
        boolean taken = cycleRepository.findByProgramIdOrderByCreatedAtDesc(cycle.getProgram().getId()).stream()
                .filter(sibling -> !sibling.getId().equals(cycle.getId()))
                .filter(sibling -> sibling.getTerm().getId().equals(termId))
                .anyMatch(sibling -> sibling.getStatus() != AcademicOfferingCycleStatus.REJECTED);
        if (taken) {
            throw new CycleAlreadyInProgressException();
        }
    }
}
