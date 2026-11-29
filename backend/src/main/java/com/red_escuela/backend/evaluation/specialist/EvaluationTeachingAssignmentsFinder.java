package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.api.CycleSectionRef;
import com.red_escuela.backend.academicstructure.api.InstructorActiveSectionsFinder;
import com.red_escuela.backend.evaluation.entity.ClosureStatus;
import com.red_escuela.backend.evaluation.entity.CommissionClosure;
import com.red_escuela.backend.evaluation.entity.ExamBoard;
import com.red_escuela.backend.evaluation.repository.CommissionClosureRepository;
import com.red_escuela.backend.evaluation.repository.ExamBoardRepository;
import com.red_escuela.backend.identity.api.StaffTeachingAssignmentsPort;
import com.red_escuela.backend.identity.api.TeachingAssignmentKind;
import com.red_escuela.backend.identity.api.TeachingAssignmentView;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Stream;

@Component
public class EvaluationTeachingAssignmentsFinder implements StaffTeachingAssignmentsPort {
    private final InstructorActiveSectionsFinder instructorActiveSectionsFinder;
    private final CommissionClosureRepository commissionClosureRepository;
    private final ExamBoardRepository examBoardRepository;
    private final Clock clock;

    public EvaluationTeachingAssignmentsFinder(InstructorActiveSectionsFinder instructorActiveSectionsFinder,
                                               CommissionClosureRepository commissionClosureRepository,
                                               ExamBoardRepository examBoardRepository, Clock clock) {
        this.clock = clock;
        this.instructorActiveSectionsFinder = instructorActiveSectionsFinder;
        this.commissionClosureRepository = commissionClosureRepository;
        this.examBoardRepository = examBoardRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<TeachingAssignmentView> findActiveTeachingAssignments(Long personId) {
        LocalDateTime now = LocalDateTime.now(clock);
        Stream<TeachingAssignmentView> openClosureReports = instructorActiveSectionsFinder
                .findActiveSectionsOfPerson(personId, now).stream()
                .flatMap(this::openClosureReportOf);
        Stream<TeachingAssignmentView> scheduledBoards = examBoardRepository
                .findScheduledBoardsOfTribunalMember(personId, now).stream()
                .map(this::toExamBoardAssignment);
        return Stream.concat(openClosureReports, scheduledBoards).toList();
    }

    private Stream<TeachingAssignmentView> openClosureReportOf(CycleSectionRef section) {
        return commissionClosureRepository.findBySectionKindAndSectionId(section.kind(), section.id()).stream()
                .filter(this::isOpen)
                .map(closure -> new TeachingAssignmentView(TeachingAssignmentKind.OPEN_CLOSURE_REPORT, closure.getId(),
                        "Acta de " + section.name()));
    }

    private boolean isOpen(CommissionClosure closure) {
        return closure.getStatus() != ClosureStatus.CLOSED;
    }

    private TeachingAssignmentView toExamBoardAssignment(ExamBoard examBoard) {
        return new TeachingAssignmentView(TeachingAssignmentKind.EXAM_BOARD, examBoard.getId(),
                "Mesa del " + examBoard.getExamDate().toLocalDate());
    }
}
