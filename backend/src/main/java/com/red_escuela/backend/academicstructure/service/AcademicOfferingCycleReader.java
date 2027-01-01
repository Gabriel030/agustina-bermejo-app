package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.dto.AcademicOfferingCycleResponse;
import com.red_escuela.backend.academicstructure.dto.CycleSectionResponse;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycle;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.entity.CourseSectionModificationProposal;
import com.red_escuela.backend.academicstructure.entity.SectionModificationProposal;
import com.red_escuela.backend.academicstructure.entity.SectionScheduleSlot;
import com.red_escuela.backend.academicstructure.exception.CycleNotFoundException;
import com.red_escuela.backend.academicstructure.repository.AcademicOfferingCycleRepository;
import com.red_escuela.backend.academicstructure.repository.CourseSubjectSectionRepository;
import com.red_escuela.backend.academicstructure.repository.CourseSectionModificationProposalRepository;
import com.red_escuela.backend.academicstructure.repository.SectionModificationProposalRepository;
import com.red_escuela.backend.academicstructure.repository.SectionScheduleSlotRepository;
import com.red_escuela.backend.academicstructure.repository.SubjectSectionRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Component
public class AcademicOfferingCycleReader {

    private final AcademicOfferingCycleRepository cycleRepository;
    private final SubjectSectionRepository subjectSectionRepository;
    private final CourseSubjectSectionRepository courseSectionRepository;
    private final SectionScheduleSlotRepository slotRepository;
    private final SectionModificationProposalRepository proposalRepository;
    private final CourseSectionModificationProposalRepository courseProposalRepository;
    private final CycleSectionPreceptorsResolver preceptorsResolver;

    public AcademicOfferingCycleReader(
            AcademicOfferingCycleRepository cycleRepository,
            SubjectSectionRepository subjectSectionRepository,
            CourseSubjectSectionRepository courseSectionRepository,
            SectionScheduleSlotRepository slotRepository,
            SectionModificationProposalRepository proposalRepository,
            CourseSectionModificationProposalRepository courseProposalRepository,
            CycleSectionPreceptorsResolver preceptorsResolver
    ) {
        this.cycleRepository = cycleRepository;
        this.subjectSectionRepository = subjectSectionRepository;
        this.courseSectionRepository = courseSectionRepository;
        this.slotRepository = slotRepository;
        this.proposalRepository = proposalRepository;
        this.courseProposalRepository = courseProposalRepository;
        this.preceptorsResolver = preceptorsResolver;
    }

    @Transactional(readOnly = true)
    public AcademicOfferingCycleResponse readCycle(Long cycleId) {
        var cycle = cycleRepository.findById(cycleId)
                .orElseThrow(() -> new CycleNotFoundException(cycleId));
        return AcademicOfferingCycleResponse.from(cycle, sectionCounts(List.of(cycle)).getOrDefault(cycleId, 0L));
    }

    @Transactional(readOnly = true)
    public List<AcademicOfferingCycleResponse> listCycles(Long programId, Long courseId, AcademicOfferingCycleStatus status) {
        if (programId != null) {
            return toResponses(cycleRepository.findByProgramIdOrderByCreatedAtDesc(programId));
        }
        if (courseId != null) {
            return withCourseSections(toResponses(cycleRepository.findByCourseIdOrderByCreatedAtDesc(courseId)));
        }
        if (status != null) {
            return toResponses(cycleRepository.findByStatus(status));
        }
        return toResponses(cycleRepository.findAll());
    }

    private List<AcademicOfferingCycleResponse> toResponses(List<AcademicOfferingCycle> cycles) {
        var counts = sectionCounts(cycles);
        return cycles.stream()
                .map(c -> AcademicOfferingCycleResponse.from(c, counts.getOrDefault(c.getId(), 0L)))
                .toList();
    }

    private List<AcademicOfferingCycleResponse> withCourseSections(List<AcademicOfferingCycleResponse> responses) {
        if (responses.isEmpty()) {
            return responses;
        }
        var sections = courseSectionRepository.findByAcademicOfferingCycleIdInOrderById(
                responses.stream().map(AcademicOfferingCycleResponse::id).toList());
        var preceptors = preceptorsResolver.resolveForCourseSections(sections.stream().map(s -> s.getId()).toList());
        var sectionsByCycle = sections.stream()
                .collect(Collectors.groupingBy(s -> s.getAcademicOfferingCycle().getId()));
        return responses.stream()
                .map(response -> {
                    var own = sectionsByCycle.getOrDefault(response.id(), List.of());
                    return response.withSections(
                            own.stream().map(s -> s.getCode()).filter(Objects::nonNull).toList(),
                            own.stream()
                                    .flatMap(s -> preceptors.getOrDefault(s.getId(), List.of()).stream())
                                    .map(CycleSectionResponse.PreceptorInfo::personName)
                                    .distinct()
                                    .toList());
                })
                .toList();
    }

    private Map<Long, Long> sectionCounts(List<AcademicOfferingCycle> cycles) {
        if (cycles.isEmpty()) {
            return Map.of();
        }
        var ids = cycles.stream().map(AcademicOfferingCycle::getId).toList();
        var counts = new HashMap<Long, Long>();
        subjectSectionRepository.countByCycleIds(ids).forEach(c -> counts.merge(c.cycleId(), c.sections(), Long::sum));
        courseSectionRepository.countByCycleIds(ids).forEach(c -> counts.merge(c.cycleId(), c.sections(), Long::sum));
        return counts;
    }

    @Transactional(readOnly = true)
    public List<CycleSectionResponse> listCycleSections(Long cycleId) {
        var cycle = cycleRepository.findById(cycleId)
                .orElseThrow(() -> new CycleNotFoundException(cycleId));
        if (cycle.getProgram() != null) {
            var sections = subjectSectionRepository.findByAcademicOfferingCycleId(cycleId);
            var ids = sections.stream().map(s -> s.getId()).toList();
            var slotsBySection = ids.isEmpty() ? Map.<Long, List<SectionScheduleSlot>>of()
                    : slotRepository.findBySubjectSectionIdInOrderByIdAsc(ids).stream()
                            .collect(Collectors.groupingBy(sl -> sl.getSubjectSection().getId()));
            var proposalBySection = ids.isEmpty() ? Map.<Long, SectionModificationProposal>of()
                    : proposalRepository.findLatestBySubjectSectionIds(ids).stream()
                            .collect(Collectors.toMap(p -> p.getSubjectSection().getId(), p -> p));
            var preceptorsBySection = preceptorsResolver.resolveForSubjectSections(ids);
            return sections.stream()
                    .map(s -> CycleSectionResponse.fromSubjectSection(
                            s,
                            slotsBySection.getOrDefault(s.getId(), List.of()),
                            proposalBySection.get(s.getId()),
                            preceptorsBySection.getOrDefault(s.getId(), List.of())))
                    .toList();
        }
        var sections = courseSectionRepository.findByAcademicOfferingCycleId(cycleId);
        var ids = sections.stream().map(s -> s.getId()).toList();
        var slotsBySection = ids.isEmpty() ? Map.<Long, List<SectionScheduleSlot>>of()
                : slotRepository.findByCourseSectionIdInOrderByIdAsc(ids).stream()
                        .collect(Collectors.groupingBy(sl -> sl.getCourseSection().getId()));
        var proposalBySection = ids.isEmpty() ? Map.<Long, CourseSectionModificationProposal>of()
                : courseProposalRepository.findLatestByCourseSectionIds(ids).stream()
                        .collect(Collectors.toMap(p -> p.getCourseSection().getId(), p -> p));
        var preceptorsBySection = preceptorsResolver.resolveForCourseSections(ids);
        return sections.stream()
                .map(s -> CycleSectionResponse.fromCourseSection(s, slotsBySection.getOrDefault(s.getId(), List.of()),
                        proposalBySection.get(s.getId()),
                        preceptorsBySection.getOrDefault(s.getId(), List.of())))
                .toList();
    }
}
