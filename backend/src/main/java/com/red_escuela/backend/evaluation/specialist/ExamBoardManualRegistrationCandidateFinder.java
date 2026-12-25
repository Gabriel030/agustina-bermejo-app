package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.enrollment.api.FinalExamCandidateFinder;
import com.red_escuela.backend.enrollment.api.FinalExamCandidateView;
import com.red_escuela.backend.evaluation.dto.ExamBoardManualRegistrationCandidateResponse;
import com.red_escuela.backend.evaluation.entity.ExamBoard;
import com.red_escuela.backend.evaluation.entity.ExamBoardEnrollmentKind;
import com.red_escuela.backend.evaluation.entity.ExamBoardRegistration;
import com.red_escuela.backend.evaluation.entity.ExamBoardRegistrationStatus;
import com.red_escuela.backend.evaluation.exception.ExamBoardNotFoundException;
import com.red_escuela.backend.evaluation.repository.ExamBoardRegistrationRepository;
import com.red_escuela.backend.evaluation.repository.ExamBoardRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@Transactional(readOnly = true)
public class ExamBoardManualRegistrationCandidateFinder {

    private final ExamBoardRepository examBoardRepository;
    private final ExamBoardRegistrationRepository registrationRepository;
    private final FinalExamCandidateFinder finalExamCandidateFinder;

    public ExamBoardManualRegistrationCandidateFinder(ExamBoardRepository examBoardRepository,
            ExamBoardRegistrationRepository registrationRepository,
            FinalExamCandidateFinder finalExamCandidateFinder) {
        this.examBoardRepository = examBoardRepository;
        this.registrationRepository = registrationRepository;
        this.finalExamCandidateFinder = finalExamCandidateFinder;
    }

    public List<ExamBoardManualRegistrationCandidateResponse> find(Long examBoardId, String query) {
        ExamBoard examBoard = examBoardRepository.findById(examBoardId)
                .orElseThrow(() -> new ExamBoardNotFoundException(examBoardId));
        List<ExamBoardRegistration> standing = registrationRepository.findByExamBoardId(examBoardId).stream()
                .filter(registration -> registration.getStatus() != ExamBoardRegistrationStatus.WITHDRAWN)
                .toList();
        List<ExamBoardManualRegistrationCandidateResponse> candidates = new ArrayList<>();
        candidates.addAll(programCandidates(examBoard, query, standing));
        candidates.addAll(courseCandidates(examBoard, query, standing));
        return candidates;
    }

    private List<ExamBoardManualRegistrationCandidateResponse> programCandidates(ExamBoard examBoard, String query,
                                                                                List<ExamBoardRegistration> standing) {
        if (examBoard.getSubject() == null) {
            return List.of();
        }
        Set<Long> registeredEnrollmentIds = standing.stream()
                .filter(registration -> registration.getProgramSubjectSectionEnrollment() != null)
                .map(registration -> registration.getProgramSubjectSectionEnrollment().getId())
                .collect(Collectors.toSet());
        return finalExamCandidateFinder.findProgramCandidates(examBoard.getSubject().getId(), query).stream()
                .map(view -> responseOf(view, ExamBoardEnrollmentKind.PROGRAM, registeredEnrollmentIds))
                .toList();
    }

    private List<ExamBoardManualRegistrationCandidateResponse> courseCandidates(ExamBoard examBoard, String query,
                                                                               List<ExamBoardRegistration> standing) {
        if (examBoard.getCourseSubject() == null) {
            return List.of();
        }
        Set<Long> registeredEnrollmentIds = standing.stream()
                .filter(registration -> registration.getCourseSubjectSectionEnrollment() != null)
                .map(registration -> registration.getCourseSubjectSectionEnrollment().getId())
                .collect(Collectors.toSet());
        return finalExamCandidateFinder.findCourseCandidates(examBoard.getCourseSubject().getId(), query).stream()
                .map(view -> responseOf(view, ExamBoardEnrollmentKind.COURSE, registeredEnrollmentIds))
                .toList();
    }

    private ExamBoardManualRegistrationCandidateResponse responseOf(FinalExamCandidateView view, ExamBoardEnrollmentKind kind,
                                                                    Set<Long> registeredEnrollmentIds) {
        boolean program = kind == ExamBoardEnrollmentKind.PROGRAM;
        return new ExamBoardManualRegistrationCandidateResponse(view.personId(), view.name(), view.lastname(), view.dni(), kind,
                program ? view.enrollmentId() : null, program ? null : view.enrollmentId(), view.titleName(),
                registeredEnrollmentIds.contains(view.enrollmentId()));
    }
}
