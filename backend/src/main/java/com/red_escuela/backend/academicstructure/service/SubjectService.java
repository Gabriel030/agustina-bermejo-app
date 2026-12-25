package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.dto.CreateSubjectRequest;
import com.red_escuela.backend.academicstructure.dto.UpdateSubjectRequest;
import com.red_escuela.backend.academicstructure.dto.ChangeGradePublicationCircuitRequest;
import com.red_escuela.backend.academicstructure.dto.ChangeSubjectDebtBlockRequest;
import com.red_escuela.backend.academicstructure.dto.SubjectResponse;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectStatus;
import com.red_escuela.backend.academicstructure.exception.SubjectAlreadyExistsException;
import com.red_escuela.backend.academicstructure.exception.SubjectCriticalFieldsLockedException;
import com.red_escuela.backend.academicstructure.api.SectionEvaluationSetupPort;
import com.red_escuela.backend.academicstructure.api.SubjectNotFoundException;
import com.red_escuela.backend.academicstructure.exception.SubjectEvaluationSchemeLockedException;
import com.red_escuela.backend.academicstructure.exception.SubjectEvaluationSchemeRequiredException;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectRepository;
import com.red_escuela.backend.academicstructure.repository.SubjectRepository;
import com.red_escuela.backend.academicstructure.repository.SubjectSectionRepository;
import com.red_escuela.backend.shared.domain.StatusType;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class SubjectService {
    private final SubjectRepository subjectRepository;
    private final SubjectSectionRepository subjectSectionRepository;
    private final ProgramSubjectRepository programSubjectRepository;

    private final SectionEvaluationSetupPort evaluationSetupPort;
    private final SubjectDebtBlockChanger debtBlockChanger;

    public SubjectService(SubjectRepository subjectRepository, SubjectSectionRepository subjectSectionRepository,
                          ProgramSubjectRepository programSubjectRepository,
                          SectionEvaluationSetupPort evaluationSetupPort, SubjectDebtBlockChanger debtBlockChanger) {
        this.debtBlockChanger = debtBlockChanger;
        this.subjectRepository = subjectRepository;
        this.subjectSectionRepository = subjectSectionRepository;
        this.programSubjectRepository = programSubjectRepository;
        this.evaluationSetupPort = evaluationSetupPort;
    }

    @Transactional
    public Subject create(CreateSubjectRequest request) {
        if (request.evaluationSchemeId() == null) {
            throw new SubjectEvaluationSchemeRequiredException();
        }
        evaluationSetupPort.requireEvaluationSchemeExists(request.evaluationSchemeId());
        Subject subject = Subject.builder()
                .name(request.name())
                .code(request.code())
                .description(request.description())
                .weeklyHours(request.weeklyHours())
                .weeklyHoursLab(request.weeklyHoursLab())
                .gradeMode(request.gradeMode())
                .evaluationSchemeId(request.evaluationSchemeId())
                .periodType(request.periodType())
                .build();
        subject.setMaxFinalExamAttempts(request.maxFinalExamAttempts());
        subject.changeRegularityValidityYears(request.regularityValidityYears());
        subject.setLateExamAllowed(request.lateExamAllowed() == null || request.lateExamAllowed());
        subject.setExcludedFromGraduation(Boolean.TRUE.equals(request.excludedFromGraduation()));
        subject.setExcludedFromAverage(Boolean.TRUE.equals(request.excludedFromAverage()));
        subject.setFreeExamAllowed(Boolean.TRUE.equals(request.freeExamAllowed()));
        Optional<String> previousDebtBlock = debtBlockChanger.changeSubjectDebtBlock(subject, request.enrollmentDebtBlock(), request.finalDebtBlock());
        try {
            Subject saved = subjectRepository.saveAndFlush(subject);
            previousDebtBlock.ifPresent(previous -> debtBlockChanger.recordSubjectDebtBlockChange(saved, previous));
            return saved;
        } catch (DataIntegrityViolationException e) {
            throw new SubjectAlreadyExistsException(request.name());
        }
    }

    @Transactional
    public Subject update(Long id, UpdateSubjectRequest request) {
        Subject subject = findOrThrow(id);
        subject.requireEditable();
        if (subject.isCriticalFieldsChangeBlocked(subjectSectionRepository.existsBySubjectId(id), request.gradeMode(),
                request.maxFinalExamAttempts(), request.weeklyHours(), request.weeklyHoursLab())) {
            throw new SubjectCriticalFieldsLockedException(id);
        }
        if (request.evaluationSchemeId() != null && !request.evaluationSchemeId().equals(subject.getEvaluationSchemeId())) {
            requireEvaluationSchemeReassignable(subject);
            evaluationSetupPort.requireEvaluationSchemeExists(request.evaluationSchemeId());
        }
        Optional.ofNullable(request.code()).ifPresent(subject::changeCode);
        Optional.ofNullable(request.name()).ifPresent(subject::setName);
        Optional.ofNullable(request.description()).ifPresent(subject::setDescription);
        Optional.ofNullable(request.weeklyHours()).ifPresent(subject::setWeeklyHours);
        Optional.ofNullable(request.weeklyHoursLab()).ifPresent(subject::setWeeklyHoursLab);
        Optional.ofNullable(request.gradeMode()).ifPresent(subject::setGradeMode);
        Optional.ofNullable(request.maxFinalExamAttempts()).ifPresent(subject::setMaxFinalExamAttempts);
        Optional.ofNullable(request.evaluationSchemeId()).ifPresent(subject::setEvaluationSchemeId);
        Optional.ofNullable(request.periodType()).ifPresent(subject::setPeriodType);
        Optional.ofNullable(request.regularityValidityYears()).ifPresent(subject::changeRegularityValidityYears);
        Optional.ofNullable(request.lateExamAllowed()).ifPresent(subject::setLateExamAllowed);
        Optional.ofNullable(request.excludedFromGraduation()).ifPresent(subject::setExcludedFromGraduation);
        Optional.ofNullable(request.excludedFromAverage()).ifPresent(subject::setExcludedFromAverage);
        Optional.ofNullable(request.freeExamAllowed()).ifPresent(subject::setFreeExamAllowed);
        Optional<String> previousDebtBlock = debtBlockChanger.changeSubjectDebtBlock(subject, request.enrollmentDebtBlock(), request.finalDebtBlock());
        try {
            Subject saved = subjectRepository.saveAndFlush(subject);
            previousDebtBlock.ifPresent(previous -> debtBlockChanger.recordSubjectDebtBlockChange(saved, previous));
            return saved;
        } catch (DataIntegrityViolationException e) {
            throw new SubjectAlreadyExistsException(subject.getName());
        }
    }

    private void requireEvaluationSchemeReassignable(Subject subject) {
        boolean hasGrades = subjectSectionRepository.findBySubjectId(subject.getId()).stream()
                .anyMatch(section -> evaluationSetupPort.hasGradesLoadedInProgramSection(section.getId()));
        if (hasGrades) {
            throw new SubjectEvaluationSchemeLockedException(subject.getId());
        }
    }

    @Transactional
    public SubjectResponse changeGradePublicationCircuit(Long id, ChangeGradePublicationCircuitRequest request) {
        Subject subject = findOrThrow(id);
        subject.setGradePublicationCircuit(request.gradePublicationCircuit());
        return SubjectResponse.from(subjectRepository.save(subject));
    }

    @Transactional
    public SubjectResponse changeDebtBlock(Long id, ChangeSubjectDebtBlockRequest request) {
        Subject subject = findOrThrow(id);
        Optional<String> previousDebtBlock = debtBlockChanger.changeSubjectDebtBlock(subject, request.enrollmentDebtBlock(), request.finalDebtBlock());
        Subject saved = subjectRepository.save(subject);
        previousDebtBlock.ifPresent(previous -> debtBlockChanger.recordSubjectDebtBlockChange(saved, previous, request.reason()));
        return SubjectResponse.from(saved);
    }

    @Transactional
    public Subject submitForApproval(Long id) {
        Subject subject = findOrThrow(id);
        subject.submitForApproval();
        return subjectRepository.save(subject);
    }

    @Transactional
    public Subject approve(Long id) {
        Subject subject = findOrThrow(id);
        subject.approve();
        return subjectRepository.save(subject);
    }

    @Transactional
    public Subject reject(Long id, String reason) {
        Subject subject = findOrThrow(id);
        subject.reject(reason.trim());
        return subjectRepository.save(subject);
    }

    public List<Subject> list(SubjectStatus status) {
        return status == null ? subjectRepository.findAll() : subjectRepository.findByStatus(status);
    }

    @Transactional(readOnly = true)
    public List<SubjectResponse> listWithUsage(SubjectStatus status) {
        List<Subject> subjects = list(status);
        if (subjects.isEmpty()) {
            return List.of();
        }
        List<Long> ids = subjects.stream().map(Subject::getId).toList();
        Map<Long, List<String>> programNamesBySubjectId = programSubjectRepository.findProgramNamesBySubjectIds(ids).stream()
                .collect(Collectors.groupingBy(ProgramSubjectRepository.SubjectProgramName::getSubjectId,
                        Collectors.mapping(ProgramSubjectRepository.SubjectProgramName::getProgramName, Collectors.toList())));
        Map<Long, Long> sectionCountBySubjectId = subjectSectionRepository.countBySubjectIdsAndStatus(ids, StatusType.ACTIVE).stream()
                .collect(Collectors.toMap(SubjectSectionRepository.SubjectSectionCount::getSubjectId,
                        SubjectSectionRepository.SubjectSectionCount::getSectionCount));
        return subjects.stream()
                .map(subject -> SubjectResponse.from(subject).withUsage(
                        programNamesBySubjectId.getOrDefault(subject.getId(), List.of()).stream().sorted().toList(),
                        sectionCountBySubjectId.getOrDefault(subject.getId(), 0L)))
                .toList();
    }

    public Subject get(Long id) {
        return findOrThrow(id);
    }

    @Transactional
    public void deactivate(Long id) {
        Subject subject = findOrThrow(id);
        subject.deactivate();
        subjectRepository.save(subject);
    }

    @Transactional
    public void reactivate(Long id) {
        Subject subject = findOrThrow(id);
        subject.reactivate();
        subjectRepository.save(subject);
    }

    private Subject findOrThrow(Long id) {
        return subjectRepository.findById(id).orElseThrow(() -> new SubjectNotFoundException(id));
    }
}
