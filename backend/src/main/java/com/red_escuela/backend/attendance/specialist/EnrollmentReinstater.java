package com.red_escuela.backend.attendance.specialist;

import com.red_escuela.backend.attendance.api.AttendanceStandingReader;
import com.red_escuela.backend.attendance.dto.ReinstatementResponse;
import com.red_escuela.backend.attendance.entity.AttendanceReinstatement;
import com.red_escuela.backend.attendance.entity.AttendanceReinstatementSetting;
import com.red_escuela.backend.attendance.exception.EnrollmentAlreadyReinstatedException;
import com.red_escuela.backend.attendance.exception.EnrollmentNotFreeByAbsencesException;
import com.red_escuela.backend.attendance.exception.ReinstatementNotFoundException;
import com.red_escuela.backend.attendance.policy.ReinstatementPolicy;
import com.red_escuela.backend.attendance.repository.AttendanceReinstatementRepository;
import com.red_escuela.backend.attendance.repository.AttendanceReinstatementSettingRepository;
import com.red_escuela.backend.enrollment.api.SectionEnrollmentFinder;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EnrollmentReinstater {

    private final AttendanceReinstatementRepository reinstatementRepository;
    private final AttendanceReinstatementSettingRepository settingRepository;
    private final SectionEnrollmentFinder sectionEnrollmentFinder;
    private final AttendanceStandingReader standingReader;
    private final AttendanceActorResolver actorResolver;
    private final ReinstatementPolicy policy = new ReinstatementPolicy();

    public EnrollmentReinstater(AttendanceReinstatementRepository reinstatementRepository,
                                AttendanceReinstatementSettingRepository settingRepository,
                                SectionEnrollmentFinder sectionEnrollmentFinder,
                                AttendanceStandingReader standingReader,
                                AttendanceActorResolver actorResolver) {
        this.reinstatementRepository = reinstatementRepository;
        this.settingRepository = settingRepository;
        this.sectionEnrollmentFinder = sectionEnrollmentFinder;
        this.standingReader = standingReader;
        this.actorResolver = actorResolver;
    }

    @Transactional
    public ReinstatementResponse reinstate(Long enrollmentId, String reason) {
        String normalizedReason = policy.normalizedReason(reason);
        SubjectSectionEnrollment enrollment = sectionEnrollmentFinder.findProgramEnrollment(enrollmentId);
        if (reinstatementRepository.findByProgramEnrollmentId(enrollmentId).isPresent()) {
            throw new EnrollmentAlreadyReinstatedException(enrollmentId);
        }
        Integer limit = settingRepository.findById(AttendanceReinstatementSetting.SINGLETON_ID)
                .map(AttendanceReinstatementSetting::getMaxPerStudentAndCycle).orElse(null);
        Long studentId = enrollment.getStudent().getId();
        Long cycleId = enrollment.getSubjectSection().getAcademicOfferingCycle() == null
                ? null : enrollment.getSubjectSection().getAcademicOfferingCycle().getId();
        policy.requireWithinLimit(limit, cycleId == null ? 0 : reinstatementRepository.countByStudentIdAndCycleId(studentId, cycleId));
        if (!standingReader.readProgramEnrollmentStanding(enrollmentId).exceedsAbsenceLimit()) {
            throw new EnrollmentNotFreeByAbsencesException(enrollmentId);
        }
        AttendanceReinstatement reinstatement = new AttendanceReinstatement();
        reinstatement.setProgramEnrollmentId(enrollmentId);
        reinstatement.setStudentId(studentId);
        reinstatement.setCycleId(cycleId);
        reinstatement.setReason(normalizedReason);
        reinstatement.setReinstatedById(actorResolver.currentActor().getId());
        reinstatement.setCreatedAt(ApplicationTime.now());
        return ReinstatementResponse.from(reinstatementRepository.save(reinstatement));
    }

    @Transactional(readOnly = true)
    public ReinstatementResponse find(Long enrollmentId) {
        return reinstatementRepository.findByProgramEnrollmentId(enrollmentId)
                .map(ReinstatementResponse::from)
                .orElseThrow(() -> new ReinstatementNotFoundException(enrollmentId));
    }
}
