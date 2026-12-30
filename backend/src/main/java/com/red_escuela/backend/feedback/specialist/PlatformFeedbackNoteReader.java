package com.red_escuela.backend.feedback.specialist;

import com.red_escuela.backend.feedback.domain.PlatformFeedbackNoteView;
import com.red_escuela.backend.feedback.entity.PlatformFeedbackNote;
import com.red_escuela.backend.feedback.repository.PlatformFeedbackNoteRepository;
import com.red_escuela.backend.identity.api.PersonNameFinder;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class PlatformFeedbackNoteReader {

    private static final String UNKNOWN_AUTHOR = "Sin autor";

    private final PlatformFeedbackNoteRepository platformFeedbackNoteRepository;
    private final PersonNameFinder personNameFinder;

    public PlatformFeedbackNoteReader(PlatformFeedbackNoteRepository platformFeedbackNoteRepository, PersonNameFinder personNameFinder) {
        this.platformFeedbackNoteRepository = platformFeedbackNoteRepository;
        this.personNameFinder = personNameFinder;
    }

    @Transactional(readOnly = true)
    public List<PlatformFeedbackNoteView> readNotesOf(UUID feedbackId) {
        List<PlatformFeedbackNote> notes = platformFeedbackNoteRepository.findByFeedbackIdOrderByCreatedAtAsc(feedbackId);
        Set<Long> authorIds = notes.stream().map(PlatformFeedbackNote::getAuthorPersonId).collect(Collectors.toSet());
        Map<Long, String> authorNames = personNameFinder.findFullNamesByPersonId(authorIds);
        return notes.stream().map(note -> viewOf(note, authorNames)).toList();
    }

    @Transactional(readOnly = true)
    public PlatformFeedbackNoteView viewOf(PlatformFeedbackNote note) {
        Map<Long, String> authorNames = personNameFinder.findFullNamesByPersonId(Set.of(note.getAuthorPersonId()));
        return viewOf(note, authorNames);
    }

    private static PlatformFeedbackNoteView viewOf(PlatformFeedbackNote note, Map<Long, String> authorNames) {
        String authorName = authorNames.getOrDefault(note.getAuthorPersonId(), UNKNOWN_AUTHOR);
        return new PlatformFeedbackNoteView(note.getId(), note.getBody(), authorName, note.getCreatedAt());
    }
}
