package com.red_escuela.backend.enrollment.specialist;

import com.red_escuela.backend.academicstructure.api.AcademicOfferingFinder;
import com.red_escuela.backend.enrollment.api.ProgramProgressReader;
import com.red_escuela.backend.enrollment.api.SubjectApprovalLookup;
import com.red_escuela.backend.enrollment.api.SubjectStanding;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository.GraduationImpactCandidateRow;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@Transactional(readOnly = true)
public class SubjectGraduationImpactFinder {

    private static final List<ProgramEnrollmentStatus> OPEN_STATUSES =
            List.of(ProgramEnrollmentStatus.ENROLLED, ProgramEnrollmentStatus.PAUSED);

    private final ProgramEnrollmentRepository programEnrollmentRepository;
    private final ProgramProgressReader programProgressReader;
    private final SubjectApprovalLookup subjectApprovalLookup;
    private final AcademicOfferingFinder academicOfferingFinder;

    public SubjectGraduationImpactFinder(ProgramEnrollmentRepository programEnrollmentRepository,
            ProgramProgressReader programProgressReader, SubjectApprovalLookup subjectApprovalLookup,
            AcademicOfferingFinder academicOfferingFinder) {
        this.programEnrollmentRepository = programEnrollmentRepository;
        this.programProgressReader = programProgressReader;
        this.subjectApprovalLookup = subjectApprovalLookup;
        this.academicOfferingFinder = academicOfferingFinder;
    }

    public List<GraduationImpactedEnrollment> findImpacted(Long subjectId, boolean excludedFromGraduation) {
        academicOfferingFinder.findSubject(subjectId);
        List<GraduationImpactCandidateRow> candidates =
                programEnrollmentRepository.findGraduationImpactCandidates(subjectId, OPEN_STATUSES);
        return candidates.stream()
                .map(candidate -> impactOf(candidate, subjectId, excludedFromGraduation))
                .filter(GraduationImpactedEnrollment::changesEligibility)
                .toList();
    }

    private GraduationImpactedEnrollment impactOf(GraduationImpactCandidateRow candidate, Long subjectId,
            boolean excludedFromGraduation) {
        Long programEnrollmentId = candidate.getEnrollmentId();
        boolean eligibleNow = programProgressReader.calculateProgress(programEnrollmentId).eligibleToComplete();
        boolean eligibleAfter = programProgressReader
                .wouldBeEligibleToComplete(programEnrollmentId, subjectId, excludedFromGraduation);
        SubjectStanding standing = subjectApprovalLookup.findHistory(programEnrollmentId)
                .getOrDefault(subjectId, SubjectStanding.NONE);
        String studentName = candidate.getLastname() + ", " + candidate.getName();
        return new GraduationImpactedEnrollment(programEnrollmentId, studentName, standing.isApproved(),
                eligibleNow, eligibleAfter);
    }
}
