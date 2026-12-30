package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.evaluation.domain.ExamBoardGradeChangeDraft;
import com.red_escuela.backend.evaluation.entity.ExamBoardGradeChange;
import com.red_escuela.backend.evaluation.repository.ExamBoardGradeChangeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class ExamBoardGradeChangeRecorder {

    private final ExamBoardGradeChangeRepository repository;
    private final Clock clock;

    public ExamBoardGradeChangeRecorder(ExamBoardGradeChangeRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional
    public ExamBoardGradeChange recordApplied(ExamBoardGradeChangeDraft draft) {
        return repository.save(ExamBoardGradeChange.applied(draft.examBoardId(), draft.registrationId(), draft.field(),
                draft.previousScore(), draft.newScore(), draft.reason(), draft.actorPersonId(), draft.instructorId(),
                LocalDateTime.now(clock)));
    }

    @Transactional
    public ExamBoardGradeChange recordPending(ExamBoardGradeChangeDraft draft) {
        return repository.save(ExamBoardGradeChange.pending(draft.examBoardId(), draft.registrationId(), draft.field(),
                draft.previousScore(), draft.newScore(), draft.reason(), draft.actorPersonId(), draft.instructorId(),
                LocalDateTime.now(clock)));
    }
}
