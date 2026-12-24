package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.academicstructure.entity.ProgramCohort;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentNotFoundException;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
@Transactional(readOnly = true)
public class ProgramEnrollmentFinder {

    private final ProgramEnrollmentRepository programEnrollmentRepository;

    public ProgramEnrollmentFinder(ProgramEnrollmentRepository programEnrollmentRepository) {
        this.programEnrollmentRepository = programEnrollmentRepository;
    }

    public ProgramEnrollment find(Long id) {
        return programEnrollmentRepository.findById(id)
                .orElseThrow(() -> new ProgramEnrollmentNotFoundException(id));
    }

    public ProgramEnrollment requireOwnedBy(Long id, Long studentId) {
        ProgramEnrollment enrollment = find(id);
        if (!enrollment.getStudent().getId().equals(studentId)) {
            throw new ProgramEnrollmentNotFoundException(id);
        }
        return enrollment;
    }

    public ProgramEnrollment requireById(Long id) {
        return find(id);
    }

    public List<Long> findIdsInStatuses(Collection<Long> ids, Collection<ProgramEnrollmentStatus> statuses) {
        return programEnrollmentRepository.findAllById(ids).stream().filter(enrollment -> statuses.contains(enrollment.getStatus()))
                .map(ProgramEnrollment::getId).sorted().toList();
    }

    public Optional<ProgramEnrollmentBilling> findBilling(Long id) {
        return programEnrollmentRepository.findById(id).map(ProgramEnrollmentFinder::billingOf);
    }

    public ProgramEnrollmentBilling requireBilling(Long id) {
        return billingOf(find(id));
    }

    public ProgramEnrollmentBilling requireBillingOwnedBy(Long id, Long studentId) {
        return billingOf(requireOwnedBy(id, studentId));
    }

    private static ProgramEnrollmentBilling billingOf(ProgramEnrollment enrollment) {
        ProgramCohort cohort = enrollment.getProgramCohort();
        return new ProgramEnrollmentBilling(enrollment.getId(), enrollment.getStudent().getId(), enrollment.getProgram().getId(),
                enrollment.getProgram().getCurrency(), enrollment.getStatus(), enrollment.getEnrollmentDate(), enrollment.getCurrentBillingTemplateId(),
                cohort == null ? null : cohort.getId(), cohort == null ? null : cohort.getTemplateId(), cohort == null ? null : cohort.getCursadaStart());
    }

    public EnrollmentBillingView requireBillingViewById(Long id) {
        ProgramEnrollment enrollment = find(id);
        Long templateId = programEnrollmentRepository.findBillingTemplateRef(id)
                .map(ProgramEnrollmentRepository.BillingTemplateRef::getTemplateId).orElse(null);
        return new EnrollmentBillingView(enrollment.getId(), enrollment.getStudent().getId(), enrollment.getProgram().getId(), null, templateId,
                enrollment.getStatus(), null, enrollment.getWithdrawalEffectiveDate(), enrollment.getWithdrawalRegisteredOn());
    }

    public List<Long> findIdsByStudentId(Long studentId) {
        return programEnrollmentRepository.findByStudentId(studentId).stream().map(ProgramEnrollment::getId).toList();
    }

    public List<Long> findIdsByStudentIdAndProgramId(Long studentId, Long programId) {
        return programEnrollmentRepository.findIdsByStudentIdAndProgramId(studentId, programId);
    }

    public Map<Long, String> findProgramNamesByEnrollmentId(Long studentId) {
        return programEnrollmentRepository.findByStudentId(studentId).stream()
                .collect(Collectors.toMap(ProgramEnrollment::getId, enrollment -> enrollment.getProgram().getName()));
    }

    public List<ProgramEnrollment> findByStudent(Long studentId) {
        return programEnrollmentRepository.findByStudentId(studentId);
    }

    public List<ProgramEnrollment> findAllById(Collection<Long> ids) {
        return programEnrollmentRepository.findAllById(ids);
    }

    public Optional<ProgramEnrollment> findById(Long id) {
        return programEnrollmentRepository.findById(id);
    }

    public List<ProgramEnrollment> findAllWithStudentAndProgramByIds(Collection<Long> ids) {
        return programEnrollmentRepository.findAllWithStudentAndProgramByIdIn(ids);
    }

    public List<Long> findIdsByProgramIdAndStatusIn(Long programId, Collection<ProgramEnrollmentStatus> statuses) {
        return programEnrollmentRepository.findIdsByProgramIdAndStatusIn(programId, statuses);
    }

    public List<Long> findDistinctStudentIdsByStatusIn(Collection<ProgramEnrollmentStatus> statuses) {
        return programEnrollmentRepository.findDistinctStudentIdsByStatusIn(statuses);
    }
}
