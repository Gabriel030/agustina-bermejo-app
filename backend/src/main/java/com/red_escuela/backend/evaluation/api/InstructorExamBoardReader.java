package com.red_escuela.backend.evaluation.api;

import com.red_escuela.backend.evaluation.entity.ExamBoard;
import com.red_escuela.backend.evaluation.repository.ExamBoardRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Component
@Transactional(readOnly = true)
public class InstructorExamBoardReader {

    private final ExamBoardRepository examBoardRepository;

    public InstructorExamBoardReader(ExamBoardRepository examBoardRepository) {
        this.examBoardRepository = examBoardRepository;
    }

    public List<InstructorExamBoardView> listForInstructor(Long instructorId, LocalDate from, LocalDate to) {
        return examBoardRepository
                .findBoardsOfTribunalInstructorBetween(instructorId, from.atStartOfDay(), to.plusDays(1).atStartOfDay())
                .stream()
                .map(this::toView)
                .toList();
    }

    private InstructorExamBoardView toView(ExamBoard board) {
        String subjectName = board.getSubject() != null ? board.getSubject().getName() : board.getCourseSubject().getName();
        return new InstructorExamBoardView(board.getId(), subjectName, board.getExamDate(), board.getClassroom(),
                board.getStatus().name());
    }
}
