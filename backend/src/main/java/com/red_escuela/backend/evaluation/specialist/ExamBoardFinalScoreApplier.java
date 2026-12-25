package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.evaluation.dto.CreateGradeItemRequest;
import com.red_escuela.backend.evaluation.entity.ExamBoard;
import com.red_escuela.backend.evaluation.entity.ExamBoardRegistration;
import com.red_escuela.backend.evaluation.entity.ExamBoardStatus;
import com.red_escuela.backend.evaluation.entity.GradeItem;
import com.red_escuela.backend.evaluation.entity.GradeItemType;
import com.red_escuela.backend.evaluation.repository.GradeItemRepository;
import com.red_escuela.backend.shared.domain.Grade;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
public class ExamBoardFinalScoreApplier {

    private final GradeItemRecorder gradeItemRecorder;
    private final GradeItemRepository gradeItemRepository;

    public ExamBoardFinalScoreApplier(GradeItemRecorder gradeItemRecorder, GradeItemRepository gradeItemRepository) {
        this.gradeItemRecorder = gradeItemRecorder;
        this.gradeItemRepository = gradeItemRepository;
    }

    @Transactional
    public void apply(ExamBoard board, ExamBoardRegistration registration, GradeItem existing, Grade score,
                      String reason, Long instructorId) {
        Long enrollmentId = enrollmentIdOf(registration);
        List<GradeItem> enrollmentItems = isCourse(registration)
                ? gradeItemRecorder.listByCourseEnrollment(enrollmentId)
                : gradeItemRecorder.listByProgramEnrollment(enrollmentId);
        int sequenceNumber = existing != null && existing.getSequenceNumber() != null
                ? existing.getSequenceNumber()
                : nextFinalSequence(enrollmentItems);
        CreateGradeItemRequest request = new CreateGradeItemRequest(
                GradeItemType.FINAL, sequenceNumber, null, board.getExamDate(), score.value(), null,
                board.getId(), reason);
        if (isCourse(registration)) {
            gradeItemRecorder.loadCourseEnrollmentGrade(enrollmentId, instructorId, request);
        } else {
            gradeItemRecorder.loadProgramEnrollmentGrade(enrollmentId, instructorId, request);
        }
    }

    @Transactional
    public void applyAuthorized(ExamBoard board, ExamBoardRegistration registration, Grade score, String reason,
                                Long instructorId, Long actorPersonId) {
        if (board.getStatus() == ExamBoardStatus.CLOSED) {
            correctOfClosedBoard(board, registration, score, reason, actorPersonId);
            return;
        }
        apply(board, registration, existingFinalOf(board, registration).orElse(null), score, reason, instructorId);
    }

    @Transactional
    public void correctOfClosedBoard(ExamBoard board, ExamBoardRegistration registration, Grade score, String reason,
                                     Long actorPersonId) {
        Long enrollmentId = enrollmentIdOf(registration);
        if (isCourse(registration)) {
            gradeItemRecorder.correctCourseFinalOfClosedBoard(enrollmentId, board.getId(), score, reason, actorPersonId);
        } else {
            gradeItemRecorder.correctProgramFinalOfClosedBoard(enrollmentId, board.getId(), score, reason, actorPersonId);
        }
    }

    public Optional<GradeItem> existingFinalOf(ExamBoard board, ExamBoardRegistration registration) {
        Long enrollmentId = enrollmentIdOf(registration);
        List<GradeItem> candidates = isCourse(registration)
                ? gradeItemRepository.findByExamBoardIdAndCourseSubjectSectionEnrollmentId(board.getId(), enrollmentId)
                : gradeItemRepository.findByExamBoardIdAndProgramSubjectSectionEnrollmentId(board.getId(), enrollmentId);
        return candidates.stream().filter(item -> item.getType() == GradeItemType.FINAL).findFirst();
    }

    private int nextFinalSequence(List<GradeItem> enrollmentItems) {
        return enrollmentItems.stream()
                .filter(item -> item.getType() == GradeItemType.FINAL)
                .map(GradeItem::getSequenceNumber)
                .filter(Objects::nonNull)
                .max(Comparator.naturalOrder())
                .orElse(0) + 1;
    }

    private boolean isCourse(ExamBoardRegistration registration) {
        return registration.getProgramSubjectSectionEnrollment() == null;
    }

    private Long enrollmentIdOf(ExamBoardRegistration registration) {
        return isCourse(registration)
                ? registration.getCourseSubjectSectionEnrollment().getId()
                : registration.getProgramSubjectSectionEnrollment().getId();
    }
}
