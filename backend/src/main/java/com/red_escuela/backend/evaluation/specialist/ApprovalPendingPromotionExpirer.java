package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.enrollment.api.SectionEnrollmentFinder;
import com.red_escuela.backend.enrollment.api.SectionEnrollmentOutcomeRecorder;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.shared.domain.Grade;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Component
public class ApprovalPendingPromotionExpirer {

    static final String EXPIRY_REASON = "Sistema: venció la promoción pendiente; la materia pasa a final";

    private final SectionEnrollmentFinder sectionEnrollmentFinder;
    private final SectionEnrollmentOutcomeRecorder sectionEnrollmentOutcomeRecorder;
    private final FinalGradeRevertAuditor finalGradeRevertAuditor;

    public ApprovalPendingPromotionExpirer(
            SectionEnrollmentFinder sectionEnrollmentFinder, SectionEnrollmentOutcomeRecorder sectionEnrollmentOutcomeRecorder,
            FinalGradeRevertAuditor finalGradeRevertAuditor) {
        this.sectionEnrollmentFinder = sectionEnrollmentFinder;
        this.sectionEnrollmentOutcomeRecorder = sectionEnrollmentOutcomeRecorder;
        this.finalGradeRevertAuditor = finalGradeRevertAuditor;
    }

    @Transactional
    public boolean expire(Long enrollmentId, LocalDate expiredOn) {
        SubjectSectionEnrollment enrollment = sectionEnrollmentFinder.findProgramEnrollment(enrollmentId);
        Grade previousScore = enrollment.getFinalScore();
        Long sectionId = enrollment.getSubjectSection().getId();
        boolean expired = sectionEnrollmentOutcomeRecorder.expirePendingPromotion(enrollmentId, expiredOn);
        if (expired) {
            finalGradeRevertAuditor.recordSystemRevert(null, null, previousScore, EXPIRY_REASON, SectionKind.PROGRAM, sectionId, enrollmentId);
        }
        return expired;
    }
}
