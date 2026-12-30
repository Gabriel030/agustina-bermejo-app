package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.api.AcademicReferenceFinder;
import com.red_escuela.backend.academicstructure.dto.InstructorSummaryResponse;
import com.red_escuela.backend.evaluation.domain.ExamBoardTribunalChangeType;
import com.red_escuela.backend.evaluation.domain.ExamBoardTribunalPlannedChange;
import com.red_escuela.backend.evaluation.dto.ExamBoardTribunalChangeResponse;
import com.red_escuela.backend.evaluation.entity.ExamBoardAudit;
import com.red_escuela.backend.evaluation.exception.ExamBoardNotFoundException;
import com.red_escuela.backend.evaluation.repository.ExamBoardAuditRepository;
import com.red_escuela.backend.evaluation.repository.ExamBoardRepository;
import com.red_escuela.backend.identity.api.PersonNameFinder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class ExamBoardTribunalHistoryReader {

    private final ExamBoardRepository examBoardRepository;
    private final ExamBoardAuditRepository auditRepository;
    private final AcademicReferenceFinder academicReferenceFinder;
    private final PersonNameFinder personNameFinder;

    public ExamBoardTribunalHistoryReader(ExamBoardRepository examBoardRepository,
            ExamBoardAuditRepository auditRepository,
            AcademicReferenceFinder academicReferenceFinder,
            PersonNameFinder personNameFinder) {
        this.examBoardRepository = examBoardRepository;
        this.auditRepository = auditRepository;
        this.academicReferenceFinder = academicReferenceFinder;
        this.personNameFinder = personNameFinder;
    }

    @Transactional(readOnly = true)
    public List<ExamBoardTribunalChangeResponse> read(Long examBoardId) {
        if (!examBoardRepository.existsById(examBoardId)) {
            throw new ExamBoardNotFoundException(examBoardId);
        }
        List<ExamBoardAudit> tribunalAudits = auditRepository.findByExamBoardIdOrderByOccurredAtAscIdAsc(examBoardId).stream()
                .filter(audit -> ExamBoardTribunalChangeType.of(audit.getAction()).isPresent())
                .toList();
        List<Long> actorIds = tribunalAudits.stream().map(ExamBoardAudit::getActorPersonId).filter(Objects::nonNull).distinct().toList();
        Map<Long, String> actorNames = personNameFinder.findFullNamesByPersonId(actorIds);
        return tribunalAudits.stream().map(audit -> toResponse(audit, actorNames)).toList();
    }

    private ExamBoardTribunalChangeResponse toResponse(ExamBoardAudit audit, Map<Long, String> actorNames) {
        ExamBoardTribunalChangeType type = ExamBoardTribunalChangeType.of(audit.getAction()).orElseThrow();
        ExamBoardTribunalPlannedChange change = ExamBoardTribunalPlannedChange.fromAudit(type, audit.getDetail());
        Long previousInstructorId = change.previousInstructorId();
        return new ExamBoardTribunalChangeResponse(
                audit.getId(),
                type,
                change.instructorId(),
                instructorName(change.instructorId()),
                previousInstructorId,
                previousInstructorId == null ? null : instructorName(previousInstructorId),
                audit.getActorPersonId(),
                audit.getActorPersonId() == null ? null : actorNames.get(audit.getActorPersonId()),
                audit.getOccurredAt());
    }

    private String instructorName(Long instructorId) {
        return InstructorSummaryResponse.from(academicReferenceFinder.findInstructor(instructorId)).name();
    }
}
