package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.api.AcademicReferenceFinder;
import com.red_escuela.backend.academicstructure.dto.InstructorSummaryResponse;
import com.red_escuela.backend.evaluation.dto.ExamBoardTribunalChangeResponse;
import com.red_escuela.backend.evaluation.entity.ExamBoardTribunalChange;
import com.red_escuela.backend.evaluation.exception.ExamBoardNotFoundException;
import com.red_escuela.backend.evaluation.repository.ExamBoardRepository;
import com.red_escuela.backend.evaluation.repository.ExamBoardTribunalChangeRepository;
import com.red_escuela.backend.identity.api.PersonNameFinder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class ExamBoardTribunalHistoryReader {

    private final ExamBoardRepository examBoardRepository;
    private final ExamBoardTribunalChangeRepository tribunalChangeRepository;
    private final AcademicReferenceFinder academicReferenceFinder;
    private final PersonNameFinder personNameFinder;

    public ExamBoardTribunalHistoryReader(ExamBoardRepository examBoardRepository,
            ExamBoardTribunalChangeRepository tribunalChangeRepository,
            AcademicReferenceFinder academicReferenceFinder,
            PersonNameFinder personNameFinder) {
        this.examBoardRepository = examBoardRepository;
        this.tribunalChangeRepository = tribunalChangeRepository;
        this.academicReferenceFinder = academicReferenceFinder;
        this.personNameFinder = personNameFinder;
    }

    @Transactional(readOnly = true)
    public List<ExamBoardTribunalChangeResponse> read(Long examBoardId) {
        if (!examBoardRepository.existsById(examBoardId)) {
            throw new ExamBoardNotFoundException(examBoardId);
        }
        List<ExamBoardTribunalChange> changes = tribunalChangeRepository.findByExamBoardIdOrderByOccurredAtAscIdAsc(examBoardId);
        List<Long> actorIds = changes.stream().map(ExamBoardTribunalChange::getActorPersonId).filter(Objects::nonNull).distinct().toList();
        Map<Long, String> actorNames = personNameFinder.findFullNamesByPersonId(actorIds);
        return changes.stream().map(change -> toResponse(change, actorNames)).toList();
    }

    private ExamBoardTribunalChangeResponse toResponse(ExamBoardTribunalChange change, Map<Long, String> actorNames) {
        Long previousInstructorId = change.getPreviousInstructorId();
        return new ExamBoardTribunalChangeResponse(
                change.getId(),
                change.getChangeType(),
                change.getInstructorId(),
                instructorName(change.getInstructorId()),
                previousInstructorId,
                previousInstructorId == null ? null : instructorName(previousInstructorId),
                change.getActorPersonId(),
                change.getActorPersonId() == null ? null : actorNames.get(change.getActorPersonId()),
                change.getOccurredAt());
    }

    private String instructorName(Long instructorId) {
        return InstructorSummaryResponse.from(academicReferenceFinder.findInstructor(instructorId)).name();
    }
}
