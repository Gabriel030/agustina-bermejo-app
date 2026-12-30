package com.red_escuela.backend.feedback.specialist;

import com.red_escuela.backend.feedback.domain.PlatformFeedbackNoteView;
import com.red_escuela.backend.feedback.entity.PlatformFeedbackNote;
import com.red_escuela.backend.feedback.exception.PlatformFeedbackEntryNotFoundException;
import com.red_escuela.backend.feedback.repository.PlatformFeedbackNoteRepository;
import com.red_escuela.backend.feedback.repository.PlatformFeedbackRepository;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Component
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class PlatformFeedbackNoteAdder {

    private final PlatformFeedbackRepository platformFeedbackRepository;
    private final PlatformFeedbackNoteRepository platformFeedbackNoteRepository;
    private final PlatformFeedbackNoteReader platformFeedbackNoteReader;
    private final PlatformFeedbackAuditRecorder platformFeedbackAuditRecorder;
    private final CurrentActorFinder currentActorFinder;
    private final Clock clock;

    public PlatformFeedbackNoteAdder(PlatformFeedbackRepository platformFeedbackRepository, PlatformFeedbackNoteRepository platformFeedbackNoteRepository,
                                     PlatformFeedbackNoteReader platformFeedbackNoteReader, PlatformFeedbackAuditRecorder platformFeedbackAuditRecorder,
                                     CurrentActorFinder currentActorFinder, Clock clock) {
        this.platformFeedbackRepository = platformFeedbackRepository;
        this.platformFeedbackNoteRepository = platformFeedbackNoteRepository;
        this.platformFeedbackNoteReader = platformFeedbackNoteReader;
        this.platformFeedbackAuditRecorder = platformFeedbackAuditRecorder;
        this.currentActorFinder = currentActorFinder;
        this.clock = clock;
    }

    @Transactional
    public PlatformFeedbackNoteView addNote(UUID feedbackId, String body) {
        if (!platformFeedbackRepository.existsById(feedbackId)) {
            throw new PlatformFeedbackEntryNotFoundException();
        }
        PlatformFeedbackNote note = platformFeedbackNoteRepository.save(PlatformFeedbackNote.builder()
                .feedbackId(feedbackId)
                .authorPersonId(currentActorFinder.currentPersonId())
                .body(body)
                .createdAt(Instant.now(clock))
                .build());
        platformFeedbackAuditRecorder.recordNoteAdded(feedbackId, note.getId());
        return platformFeedbackNoteReader.viewOf(note);
    }
}
