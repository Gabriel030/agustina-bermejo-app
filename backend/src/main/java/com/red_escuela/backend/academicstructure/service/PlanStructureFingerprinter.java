package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.domain.CurriculumPlanNotFoundException;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.entity.ProgramElectiveGroup;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.entity.ProgramSubjectCorequisite;
import com.red_escuela.backend.academicstructure.entity.ProgramSubjectPrerequisite;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramElectiveGroupRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectCorequisiteRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectPrerequisiteRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.stream.Stream;

@Component
public class PlanStructureFingerprinter {

    private final CurriculumPlanRepository curriculumPlanRepository;
    private final ProgramSubjectRepository programSubjectRepository;
    private final ProgramSubjectPrerequisiteRepository prerequisiteRepository;
    private final ProgramSubjectCorequisiteRepository corequisiteRepository;
    private final ProgramElectiveGroupRepository programElectiveGroupRepository;

    public PlanStructureFingerprinter(CurriculumPlanRepository curriculumPlanRepository,
            ProgramSubjectRepository programSubjectRepository,
            ProgramSubjectPrerequisiteRepository prerequisiteRepository,
            ProgramSubjectCorequisiteRepository corequisiteRepository,
            ProgramElectiveGroupRepository programElectiveGroupRepository) {
        this.curriculumPlanRepository = curriculumPlanRepository;
        this.programSubjectRepository = programSubjectRepository;
        this.prerequisiteRepository = prerequisiteRepository;
        this.corequisiteRepository = corequisiteRepository;
        this.programElectiveGroupRepository = programElectiveGroupRepository;
    }

    @Transactional(readOnly = true)
    public String of(Long planId) {
        CurriculumPlan plan = curriculumPlanRepository.findById(planId)
                .orElseThrow(() -> new CurriculumPlanNotFoundException(planId));
        Stream<String> planLines = Stream.of(
                "plan|" + plan.getName() + "|" + plan.getTotalCreditsRequired() + "|" + plan.getTotalHoursRequired()
                        + "|" + plan.getTotalYears() + "|" + plan.getValidFrom() + "|" + plan.getValidUntil()
                        + "|" + plan.getGraduationDeadline());
        Stream<String> subjectLines = programSubjectRepository.findByPlanIdOrderById(planId).stream()
                .map(this::subjectLine);
        Stream<String> prerequisiteLines = prerequisiteRepository.findAllOfPlan(planId).stream()
                .map(this::prerequisiteLine)
                .sorted();
        Stream<String> corequisiteLines = corequisiteRepository.findAllOfPlan(planId).stream()
                .map(this::corequisiteLine)
                .sorted();
        Stream<String> electiveRangeLines = programElectiveGroupRepository.findByProgramId(plan.getProgram().getId())
                .stream()
                .map(this::electiveRangeLine)
                .sorted();
        String canonical = Stream.of(planLines, subjectLines, prerequisiteLines, corequisiteLines, electiveRangeLines)
                .flatMap(lines -> lines)
                .reduce((left, right) -> left + "\n" + right)
                .orElse("");
        return sha256Of(canonical);
    }

    private String subjectLine(ProgramSubject subject) {
        Long electiveGroupId = subject.getElectiveGroup() == null ? null : subject.getElectiveGroup().getId();
        return "subject|" + subject.getId() + "|" + subject.getStatus() + "|" + subject.getCurricularYear()
                + "|" + subject.getCurricularTerm() + "|" + subject.getCredits() + "|" + subject.getSortOrder()
                + "|" + electiveGroupId;
    }

    private String prerequisiteLine(ProgramSubjectPrerequisite prerequisite) {
        return "prerequisite|" + prerequisite.getProgramSubject().getId() + "|"
                + prerequisite.getPrerequisiteProgramSubject().getId() + "|" + prerequisite.getRequirementType()
                + "|" + prerequisite.getMinGrade();
    }

    private String corequisiteLine(ProgramSubjectCorequisite corequisite) {
        return "corequisite|" + corequisite.getProgramSubject().getId() + "|"
                + corequisite.getCorequisiteProgramSubject().getId();
    }

    private String electiveRangeLine(ProgramElectiveGroup assignment) {
        return "electiveRange|" + assignment.getElectiveGroup().getId() + "|" + assignment.getMinRequired() + "|"
                + assignment.getMaxAllowed();
    }

    private String sha256Of(String canonical) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(canonical.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
