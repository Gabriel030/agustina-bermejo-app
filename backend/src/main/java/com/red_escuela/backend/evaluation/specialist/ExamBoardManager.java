package com.red_escuela.backend.evaluation.specialist;

import java.time.Clock;
import com.red_escuela.backend.evaluation.dto.CreateExamBoardRequest;
import com.red_escuela.backend.evaluation.dto.ExamBoardRegistrationSummaryResponse;
import com.red_escuela.backend.evaluation.dto.ExamBoardResponse;
import com.red_escuela.backend.evaluation.entity.ExamBoard;
import com.red_escuela.backend.evaluation.domain.ExamBoardTribunalComposition;
import com.red_escuela.backend.evaluation.entity.ExamBoardDefaultPresidentMode;
import com.red_escuela.backend.evaluation.entity.ExamBoardRegistration;
import com.red_escuela.backend.evaluation.entity.ExamBoardRegistrationStatus;
import com.red_escuela.backend.evaluation.entity.GradeItemType;
import com.red_escuela.backend.evaluation.exception.ExamBoardCanceledException;
import com.red_escuela.backend.evaluation.entity.ExamBoardGradeChangeStatus;
import com.red_escuela.backend.evaluation.entity.ExamBoardStatus;
import com.red_escuela.backend.evaluation.exception.ExamBoardHasPendingGradeChangesException;
import com.red_escuela.backend.evaluation.exception.ExamBoardNotFoundException;
import com.red_escuela.backend.evaluation.exception.ExamBoardWithoutTribunalException;
import com.red_escuela.backend.evaluation.repository.ExamBoardGradeChangeRepository;
import com.red_escuela.backend.evaluation.repository.ExamBoardInstructorRepository;
import com.red_escuela.backend.evaluation.repository.ExamBoardRegistrationRepository;
import com.red_escuela.backend.evaluation.repository.ExamBoardRepository;
import com.red_escuela.backend.academicstructure.api.AcademicReferenceFinder;
import com.red_escuela.backend.academicstructure.api.HolidayFinder;
import com.red_escuela.backend.academicstructure.api.InstructorFinder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import com.red_escuela.backend.evaluation.entity.GradeItem;
import com.red_escuela.backend.evaluation.exception.ExamDateOnHolidayException;
import com.red_escuela.backend.evaluation.exception.NotExamBoardTribunalMemberException;
import com.red_escuela.backend.evaluation.repository.GradeItemRepository;

@Service
public class ExamBoardManager {

    private final ExamBoardRepository examBoardRepository;
    private final ExamBoardInstructorRepository examBoardInstructorRepository;
    private final ExamBoardRegistrationRepository examBoardRegistrationRepository;
    private final AcademicReferenceFinder academicReferenceFinder;
    private final HolidayFinder holidayFinder;
    private final GradeItemRepository gradeItemRepository;
    private final ExamBoardRegistrationSummaryBuilder summaryBuilder;
    private final ExamBoardWindowValidator windowValidator;
    private final ExamBoardDateValidator rescheduleDateValidator;
    private final ExamBoardTribunalAssigner tribunalAssigner;
    private final ExamBoardSettingsEditor settingsEditor;
    private final InstructorFinder instructorFinder;
    private final ExamBoardGradeChangeRepository gradeChangeRepository;
    private final Clock clock;

    public ExamBoardManager(ExamBoardRepository examBoardRepository,
            ExamBoardInstructorRepository examBoardInstructorRepository,
            ExamBoardRegistrationRepository examBoardRegistrationRepository,
            AcademicReferenceFinder academicReferenceFinder,
            HolidayFinder holidayFinder,
            GradeItemRepository gradeItemRepository,
            ExamBoardRegistrationSummaryBuilder summaryBuilder,
            ExamBoardWindowValidator windowValidator,
            ExamBoardDateValidator rescheduleDateValidator,
            ExamBoardTribunalAssigner tribunalAssigner,
            ExamBoardSettingsEditor settingsEditor,
            InstructorFinder instructorFinder,
            ExamBoardGradeChangeRepository gradeChangeRepository,
            Clock clock) {
        this.gradeChangeRepository = gradeChangeRepository;
        this.tribunalAssigner = tribunalAssigner;
        this.settingsEditor = settingsEditor;
        this.instructorFinder = instructorFinder;
        this.rescheduleDateValidator = rescheduleDateValidator;
        this.holidayFinder = holidayFinder;
        this.gradeItemRepository = gradeItemRepository;
        this.examBoardRepository = examBoardRepository;
        this.examBoardInstructorRepository = examBoardInstructorRepository;
        this.examBoardRegistrationRepository = examBoardRegistrationRepository;
        this.academicReferenceFinder = academicReferenceFinder;
        this.summaryBuilder = summaryBuilder;
        this.windowValidator = windowValidator;
        this.clock = clock;
    }

    @Transactional
    public ExamBoard create(CreateExamBoardRequest request) {
        boolean hasSubject = request.subjectId() != null;
        boolean hasCourseSubject = request.courseSubjectId() != null;
        if (hasSubject == hasCourseSubject) {
            throw new IllegalArgumentException(
                    "La mesa de examen tiene que referenciar exactamente una materia: subjectId O courseSubjectId");
        }
        windowValidator.require(request.examDate(), request.registrationStart(), request.registrationEnd());
        var term = academicReferenceFinder.findTerm(request.termId());
        if (holidayFinder.isHoliday(request.examDate().toLocalDate())) {
            throw new ExamDateOnHolidayException(request.examDate().toLocalDate());
        }

        ExamBoard examBoard = new ExamBoard();
        if (hasSubject) {
            examBoard.setSubject(academicReferenceFinder.findSubject(request.subjectId()));
        } else {
            examBoard.setCourseSubject(academicReferenceFinder.findCourseSubject(request.courseSubjectId()));
        }
        examBoard.setTerm(term);
        examBoard.setExamDate(request.examDate());
        examBoard.setRegistrationStart(request.registrationStart());
        examBoard.setRegistrationEnd(request.registrationEnd());
        examBoard.setClassroom(request.classroom());
        examBoard.setStatus(ExamBoardStatus.SCHEDULED);
        return examBoardRepository.save(examBoard);
    }

    @Transactional
    public ExamBoard createWithTribunal(CreateExamBoardRequest request) {
        rescheduleDateValidator.requireNotInPast(request.examDate());
        ExamBoard examBoard = create(request);
        Optional<ExamBoardTribunalComposition> requested = requestedTribunalOf(request);
        if (requested.isEmpty()) {
            assignDefaultPresident(examBoard);
            return examBoard;
        }
        return tribunalAssigner.replaceTribunal(examBoard.getId(), requested.get());
    }

    @Transactional
    public ExamBoard createWithDefaultPresident(CreateExamBoardRequest request) {
        ExamBoard examBoard = create(request);
        assignDefaultPresident(examBoard);
        return examBoard;
    }

    private Optional<ExamBoardTribunalComposition> requestedTribunalOf(CreateExamBoardRequest request) {
        List<Long> memberIds = request.tribunalInstructorIdsOrEmpty().stream().distinct().toList();
        if (request.presidentInstructorId() != null) {
            return Optional.of(ExamBoardTribunalComposition.of(request.presidentInstructorId(), memberIds));
        }
        if (memberIds.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(ExamBoardTribunalComposition.of(memberIds.get(0), memberIds.subList(1, memberIds.size())));
    }

    private void assignDefaultPresident(ExamBoard examBoard) {
        if (settingsEditor.read().defaultPresidentMode() != ExamBoardDefaultPresidentMode.SUBJECT_LEAD_INSTRUCTOR) {
            return;
        }
        List<Long> leadInstructorIds = examBoard.getSubject() != null
                ? instructorFinder.findActiveLeadInstructorIdsOfSubject(examBoard.getSubject().getId())
                : instructorFinder.findActiveLeadInstructorIdsOfCourseSubject(examBoard.getCourseSubject().getId());
        if (leadInstructorIds.size() != 1) {
            return;
        }
        tribunalAssigner.replaceTribunal(examBoard.getId(), ExamBoardTribunalComposition.of(leadInstructorIds.get(0), List.of()));
    }

    public List<ExamBoard> listAvailableBySubject(Long subjectId) {
        return examBoardRepository.findBySubjectIdAndStatus(subjectId, ExamBoardStatus.SCHEDULED);
    }

    @Transactional(readOnly = true)
    public List<ExamBoardResponse> listAvailableResponsesBySubject(Long subjectId) {
        return listAvailableBySubject(subjectId).stream()
                .map(examBoard -> ExamBoardResponse.from(examBoard).withRegisteredCount(registeredCountOf(examBoard)))
                .toList();
    }

    private int registeredCountOf(ExamBoard examBoard) {
        return (int) examBoardRegistrationRepository.countByExamBoardIdAndStatus(examBoard.getId(), ExamBoardRegistrationStatus.REGISTERED);
    }

    @Transactional
    public void assignTribunal(Long examBoardId, Long instructorId) {
        tribunalAssigner.addInstructor(examBoardId, instructorId);
    }

    @Transactional
    public ExamBoard close(Long examBoardId) {
        ExamBoard examBoard = examBoardRepository.findByIdForUpdate(examBoardId)
                .orElseThrow(() -> new ExamBoardNotFoundException(examBoardId));
        if (examBoard.getStatus() == ExamBoardStatus.CANCELED) {
            throw new ExamBoardCanceledException(examBoardId);
        }
        boolean alreadyClosed = examBoard.getStatus() == ExamBoardStatus.CLOSED;
        examBoard.close(LocalDateTime.now(clock));
        if (!alreadyClosed && !examBoardInstructorRepository.existsByExamBoardId(examBoardId)) {
            throw new ExamBoardWithoutTribunalException(examBoardId);
        }
        if (gradeChangeRepository.existsByExamBoardIdAndStatus(examBoardId, ExamBoardGradeChangeStatus.PENDING_AUTHORIZATION)) {
            throw new ExamBoardHasPendingGradeChangesException(examBoardId);
        }
        settleRegistrations(examBoardId);
        return examBoardRepository.save(examBoard);
    }

    private void settleRegistrations(Long examBoardId) {
        List<GradeItem> finalGrades = gradeItemRepository.findByExamBoardId(examBoardId).stream()
                .filter(grade -> grade.getType() == GradeItemType.FINAL && grade.getScore() != null)
                .toList();
        examBoardRegistrationRepository.findByExamBoardId(examBoardId).stream()
                .filter(registration -> registration.getStatus() == ExamBoardRegistrationStatus.REGISTERED)
                .forEach(registration -> registration.setStatus(
                        hasFinalGrade(registration, finalGrades)
                                ? ExamBoardRegistrationStatus.GRADED
                                : ExamBoardRegistrationStatus.ABSENT));
    }

    private boolean hasFinalGrade(ExamBoardRegistration registration, List<GradeItem> finalGrades) {
        return finalGrades.stream().anyMatch(grade -> sameEnrollment(grade, registration));
    }

    public List<ExamBoardRegistration> listRegistrants(Long examBoardId) {
        findOrThrow(examBoardId);
        return examBoardRegistrationRepository.findByExamBoardId(examBoardId);
    }

    public List<ExamBoardRegistrationSummaryResponse> listRegistrantsWithDetail(Long examBoardId) {
        return summaryBuilder.build(examBoardId, listRegistrants(examBoardId));
    }

    public ExamBoard get(Long id) {
        return findOrThrow(id);
    }

    public List<ExamBoard> list(ExamBoardStatus status) {
        return status == null ? examBoardRepository.findAllByOrderByExamDateDesc()
                : examBoardRepository.findByStatusOrderByExamDateDesc(status);
    }

    public List<ExamBoard> listForTribunalMember(Long instructorId, ExamBoardStatus status) {
        return list(status).stream()
                .filter(examBoard -> examBoardInstructorRepository.existsByExamBoardIdAndInstructorId(examBoard.getId(), instructorId))
                .toList();
    }

    public void requireTribunalMember(Long examBoardId, Long instructorId) {
        findOrThrow(examBoardId);
        if (!examBoardInstructorRepository.existsByExamBoardIdAndInstructorId(examBoardId, instructorId)) {
            throw new NotExamBoardTribunalMemberException(instructorId, examBoardId);
        }
    }

    private boolean sameEnrollment(GradeItem grade, ExamBoardRegistration registration) {
        if (registration.getProgramSubjectSectionEnrollment() != null) {
            return grade.getProgramSubjectSectionEnrollment() != null
                    && grade.getProgramSubjectSectionEnrollment().getId().equals(registration.getProgramSubjectSectionEnrollment().getId());
        }
        return grade.getCourseSubjectSectionEnrollment() != null
                && grade.getCourseSubjectSectionEnrollment().getId().equals(registration.getCourseSubjectSectionEnrollment().getId());
    }

    private ExamBoard findOrThrow(Long id) {
        return examBoardRepository.findById(id).orElseThrow(() -> new ExamBoardNotFoundException(id));
    }
}
