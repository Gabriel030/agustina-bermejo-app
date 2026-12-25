package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.evaluation.dto.CreateGradeItemRequest;
import com.red_escuela.backend.evaluation.entity.ExamBoard;
import com.red_escuela.backend.evaluation.entity.ExamBoardRegistration;
import com.red_escuela.backend.evaluation.entity.GradeItem;
import com.red_escuela.backend.evaluation.entity.GradeItemType;
import com.red_escuela.backend.shared.domain.Grade;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Service
public class ExamBoardFinalScoreApplier {

    private final GradeItemRecorder gradeItemRecorder;

    public ExamBoardFinalScoreApplier(GradeItemRecorder gradeItemRecorder) {
        this.gradeItemRecorder = gradeItemRecorder;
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
