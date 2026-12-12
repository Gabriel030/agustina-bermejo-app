package com.red_escuela.backend.billing.service;

import com.red_escuela.backend.academicstructure.api.AcademicOfferingFinder;
import com.red_escuela.backend.academicstructure.api.SubjectRef;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.collections.service.ExamFeeOverdueDebtGuard;
import com.red_escuela.backend.billing.exception.InvalidAdHocFeeTypeException;
import com.red_escuela.backend.enrollment.api.CourseEnrollmentBilling;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentBilling;
import com.red_escuela.backend.evaluation.api.ExamBoardRegistrationFinder;
import com.red_escuela.backend.evaluation.api.ExamBoardRegistrationView;
import org.springframework.stereotype.Service;

import java.util.EnumSet;
import java.util.Set;

@Service
public class AdHocInvoiceRequestResolver {

    private static final Set<FeeType> AD_HOC_FEE_TYPES = EnumSet.of(
            FeeType.EXAM_FEE, FeeType.RETAKEN_SUBJECT_FEE, FeeType.DEGREE_ISSUANCE_FEE, FeeType.ADMINISTRATIVE_FEE);

    private final AcademicOfferingFinder academicOfferingFinder;
    private final ExamBoardRegistrationFinder examBoardRegistrationFinder;
    private final ExamFeeOverdueDebtGuard examFeeDebtGuard;

    public AdHocInvoiceRequestResolver(AcademicOfferingFinder academicOfferingFinder, ExamBoardRegistrationFinder examBoardRegistrationFinder,
                                     ExamFeeOverdueDebtGuard examFeeDebtGuard) {
        this.academicOfferingFinder = academicOfferingFinder;
        this.examBoardRegistrationFinder = examBoardRegistrationFinder;
        this.examFeeDebtGuard = examFeeDebtGuard;
    }

    public void validateFeeType(FeeType feeType) {
        if (!AD_HOC_FEE_TYPES.contains(feeType)) {
            throw new InvalidAdHocFeeTypeException(feeType);
        }
    }

    public void requireExamFeeAllowed(ProgramEnrollmentBilling enrollment, FeeType feeType) {
        examFeeDebtGuard.verifyExamFeeMayBeIssued(enrollment.studentId(), feeType);
    }

    public void requireExamFeeAllowed(CourseEnrollmentBilling enrollment, FeeType feeType) {
        examFeeDebtGuard.verifyExamFeeMayBeIssued(enrollment.studentId(), feeType);
    }

    public SubjectRef resolveSubject(Long subjectId) {
        if (subjectId == null) {
            return null;
        }
        return academicOfferingFinder.findSubject(subjectId);
    }

    public ExamBoardRegistrationView resolveExamBoardRegistration(Long examBoardRegistrationId) {
        if (examBoardRegistrationId == null) {
            return null;
        }
        return examBoardRegistrationFinder.requireById(examBoardRegistrationId);
    }
}
