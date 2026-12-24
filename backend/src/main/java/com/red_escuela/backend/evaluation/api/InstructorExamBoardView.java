package com.red_escuela.backend.evaluation.api;

import java.time.LocalDateTime;

public record InstructorExamBoardView(Long boardId, String subjectName, LocalDateTime examDateTime, String classroom,
                                      String boardStatus) {
}
