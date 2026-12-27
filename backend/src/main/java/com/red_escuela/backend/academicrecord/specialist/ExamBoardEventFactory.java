package com.red_escuela.backend.academicrecord.specialist;

import com.red_escuela.backend.academicrecord.dto.CalendarEvent;
import com.red_escuela.backend.academicrecord.dto.CalendarEventStatus;
import com.red_escuela.backend.academicrecord.dto.CalendarEventType;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class ExamBoardEventFactory {

    public CalendarEvent create(Long boardId, String subjectName, LocalDateTime examDateTime, String classroom,
                                CalendarEventStatus status, String link) {
        return new CalendarEvent("exam-" + boardId, CalendarEventType.EXAM_BOARD, examDateTime.toLocalDate(),
                examDateTime.toLocalTime(), null, "Mesa de examen: " + subjectName, subjectName,
                null, classroom, status, null, link);
    }
}
