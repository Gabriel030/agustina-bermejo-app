package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.api.AcademicReferenceFinder;
import com.red_escuela.backend.academicstructure.entity.Instructor;
import com.red_escuela.backend.evaluation.domain.ExamBoardTribunalChangeType;
import com.red_escuela.backend.evaluation.dto.ExamBoardResponse;
import com.red_escuela.backend.evaluation.entity.ExamBoard;
import com.red_escuela.backend.evaluation.entity.ExamBoardAudit;
import com.red_escuela.backend.evaluation.entity.ExamBoardAuditAction;
import com.red_escuela.backend.evaluation.entity.ExamBoardInstructor;
import com.red_escuela.backend.evaluation.entity.ExamBoardTribunalRole;
import com.red_escuela.backend.evaluation.exception.ExamBoardNotFoundException;
import com.red_escuela.backend.evaluation.exception.ExamBoardTribunalMemberAlreadyAssignedException;
import com.red_escuela.backend.evaluation.exception.LastExamBoardTribunalMemberException;
import com.red_escuela.backend.evaluation.exception.NotExamBoardTribunalMemberException;
import com.red_escuela.backend.evaluation.repository.ExamBoardAuditRepository;
import com.red_escuela.backend.evaluation.repository.ExamBoardRepository;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class ExamBoardTribunalEditor {

    private final ExamBoardRepository examBoardRepository;
    private final ExamBoardChangeChecker changeChecker;
    private final ExamBoardTribunalMemberValidator memberValidator;
    private final AcademicReferenceFinder academicReferenceFinder;
    private final ExamBoardAuditRepository auditRepository;
    private final CurrentActorFinder currentActorFinder;
    private final Clock clock;

    public ExamBoardTribunalEditor(ExamBoardRepository examBoardRepository, ExamBoardChangeChecker changeChecker,
                                   ExamBoardTribunalMemberValidator memberValidator, AcademicReferenceFinder academicReferenceFinder,
                                   ExamBoardAuditRepository auditRepository, CurrentActorFinder currentActorFinder, Clock clock) {
        this.examBoardRepository = examBoardRepository;
        this.changeChecker = changeChecker;
        this.memberValidator = memberValidator;
        this.academicReferenceFinder = academicReferenceFinder;
        this.auditRepository = auditRepository;
        this.currentActorFinder = currentActorFinder;
        this.clock = clock;
    }

    @Transactional
    public ExamBoardResponse remove(Long examBoardId, Long instructorId) {
        ExamBoard examBoard = editableBoard(examBoardId);
        List<ExamBoardInstructor> tribunal = tribunalOf(examBoard);
        ExamBoardInstructor member = memberOf(tribunal, examBoardId, instructorId);
        if (tribunal.size() == 1) {
            throw new LastExamBoardTribunalMemberException(examBoardId);
        }
        tribunal.remove(member);
        audit(examBoardId, ExamBoardAuditAction.TRIBUNAL_MEMBER_REMOVED, String.valueOf(instructorId));
        return ExamBoardResponse.from(examBoard);
    }

    @Transactional
    public ExamBoardResponse replace(Long examBoardId, Long instructorId, Long replacementId) {
        ExamBoard examBoard = editableBoard(examBoardId);
        List<ExamBoardInstructor> tribunal = tribunalOf(examBoard);
        ExamBoardInstructor member = memberOf(tribunal, examBoardId, instructorId);
        if (isMember(tribunal, replacementId)) {
            throw new ExamBoardTribunalMemberAlreadyAssignedException(replacementId, examBoardId);
        }
        memberValidator.require(examBoard, replacementId);
        Instructor replacement = academicReferenceFinder.findInstructor(replacementId);
        tribunal.remove(member);
        examBoardRepository.flush();
        tribunal.add(assignmentOf(examBoard, replacement, member.getRole()));
        ExamBoardTribunalChangeType changeType = member.isPresident()
                ? ExamBoardTribunalChangeType.PRESIDENT_REPLACED
                : ExamBoardTribunalChangeType.MEMBER_REPLACED;
        audit(examBoardId, changeType.auditAction(), instructorId + "->" + replacementId);
        return ExamBoardResponse.from(examBoard);
    }

    private ExamBoard editableBoard(Long examBoardId) {
        ExamBoard examBoard = examBoardRepository.findByIdForUpdate(examBoardId)
                .orElseThrow(() -> new ExamBoardNotFoundException(examBoardId));
        changeChecker.requireScheduled(examBoard);
        changeChecker.requireNoGrades(examBoardId);
        return examBoard;
    }

    private List<ExamBoardInstructor> tribunalOf(ExamBoard examBoard) {
        if (examBoard.getTribunal() == null) {
            examBoard.setTribunal(new ArrayList<>());
        }
        return examBoard.getTribunal();
    }

    private ExamBoardInstructor memberOf(List<ExamBoardInstructor> tribunal, Long examBoardId, Long instructorId) {
        return tribunal.stream()
                .filter(assignment -> assignment.getInstructor().getId().equals(instructorId))
                .findFirst()
                .orElseThrow(() -> new NotExamBoardTribunalMemberException(instructorId, examBoardId));
    }

    private boolean isMember(List<ExamBoardInstructor> tribunal, Long instructorId) {
        return tribunal.stream().anyMatch(assignment -> assignment.getInstructor().getId().equals(instructorId));
    }

    private ExamBoardInstructor assignmentOf(ExamBoard examBoard, Instructor instructor, ExamBoardTribunalRole role) {
        ExamBoardInstructor assignment = new ExamBoardInstructor();
        assignment.setExamBoard(examBoard);
        assignment.setInstructor(instructor);
        assignment.setRole(role);
        return assignment;
    }

    private void audit(Long examBoardId, ExamBoardAuditAction action, String detail) {
        auditRepository.save(ExamBoardAudit.builder()
                .examBoardId(examBoardId)
                .action(action)
                .actorPersonId(currentActorFinder.currentPersonId())
                .detail(detail)
                .occurredAt(LocalDateTime.now(clock))
                .build());
    }
}
