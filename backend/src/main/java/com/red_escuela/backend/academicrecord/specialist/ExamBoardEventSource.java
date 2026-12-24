package com.red_escuela.backend.academicrecord.specialist;

import com.red_escuela.backend.academicrecord.dto.CalendarEvent;
import com.red_escuela.backend.academicrecord.dto.CalendarEventStatus;
import com.red_escuela.backend.evaluation.api.InstructorExamBoardReader;
import com.red_escuela.backend.evaluation.api.InstructorExamBoardView;
import com.red_escuela.backend.evaluation.api.StudentExamBoardReader;
import com.red_escuela.backend.evaluation.api.StudentExamBoardView;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

@Component
public class ExamBoardEventSource implements CalendarEventSource {

    private static final String BOARD_SCHEDULED = "SCHEDULED";
    private static final String BOARD_CANCELED = "CANCELED";
    private static final String REGISTRATION_REGISTERED = "REGISTERED";
    private static final String REGISTRATION_WITHDRAWN = "WITHDRAWN";
    private static final String EXAM_BOARDS_LINK = "/alumno/mis-carreras";

    private final StudentExamBoardReader studentExamBoardReader;
    private final InstructorExamBoardReader instructorExamBoardReader;
    private final ExamBoardEventFactory eventFactory;
    private final Clock clock;

    public ExamBoardEventSource(StudentExamBoardReader studentExamBoardReader,
                                InstructorExamBoardReader instructorExamBoardReader,
                                ExamBoardEventFactory eventFactory, Clock clock) {
        this.studentExamBoardReader = studentExamBoardReader;
        this.instructorExamBoardReader = instructorExamBoardReader;
        this.eventFactory = eventFactory;
        this.clock = clock;
    }

    @Override
    public List<CalendarEvent> eventsFor(CalendarQuery query) {
        return Stream.concat(studentEvents(query).stream(), instructorEvents(query).stream()).toList();
    }

    private List<CalendarEvent> studentEvents(CalendarQuery query) {
        if (!query.owner().isStudent()) {
            return List.of();
        }
        LocalDateTime now = LocalDateTime.now(clock);
        return studentExamBoardReader.listForStudent(query.owner().studentId(), query.from(), query.to()).stream()
                .flatMap(view -> statusOf(view, now).map(status -> toEvent(view, status)).stream())
                .toList();
    }

    private List<CalendarEvent> instructorEvents(CalendarQuery query) {
        if (!query.owner().isInstructor()) {
            return List.of();
        }
        return instructorExamBoardReader.listForInstructor(query.owner().instructorId(), query.from(), query.to()).stream()
                .map(this::toInstructorEvent)
                .toList();
    }

    private CalendarEvent toInstructorEvent(InstructorExamBoardView view) {
        CalendarEventStatus status = BOARD_CANCELED.equals(view.boardStatus())
                ? CalendarEventStatus.CANCELED : CalendarEventStatus.SCHEDULED;
        return eventFactory.create(view.boardId(), view.subjectName(), view.examDateTime(), view.classroom(), status, null);
    }

    private Optional<CalendarEventStatus> statusOf(StudentExamBoardView view, LocalDateTime now) {
        boolean hadRegistration = view.registrationStatus() != null
                && !REGISTRATION_WITHDRAWN.equals(view.registrationStatus());
        if (BOARD_CANCELED.equals(view.boardStatus())) {
            return hadRegistration ? Optional.of(CalendarEventStatus.CANCELED) : Optional.empty();
        }
        if (hadRegistration) {
            boolean upcomingRegistration = REGISTRATION_REGISTERED.equals(view.registrationStatus())
                    && BOARD_SCHEDULED.equals(view.boardStatus()) && !view.examDateTime().isBefore(now);
            return Optional.of(upcomingRegistration ? CalendarEventStatus.REGISTERED : CalendarEventStatus.SCHEDULED);
        }
        boolean open = BOARD_SCHEDULED.equals(view.boardStatus()) && view.registrationOpen()
                && !view.examDateTime().isBefore(now);
        return open ? Optional.of(CalendarEventStatus.OPEN_FOR_REGISTRATION) : Optional.empty();
    }

    private CalendarEvent toEvent(StudentExamBoardView view, CalendarEventStatus status) {
        return eventFactory.create(view.boardId(), view.subjectName(), view.examDateTime(), view.classroom(), status,
                EXAM_BOARDS_LINK);
    }
}
