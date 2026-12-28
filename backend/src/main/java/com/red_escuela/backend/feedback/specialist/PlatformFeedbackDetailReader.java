package com.red_escuela.backend.feedback.specialist;

import com.red_escuela.backend.feedback.domain.ExpectedFeedbackAttachment;
import com.red_escuela.backend.feedback.domain.FeedbackClientContext;
import com.red_escuela.backend.feedback.domain.FeedbackRecentError;
import com.red_escuela.backend.feedback.domain.PlatformFeedbackAttachmentView;
import com.red_escuela.backend.feedback.domain.PlatformFeedbackDetail;
import com.red_escuela.backend.feedback.domain.PlatformFeedbackInstitutes;
import com.red_escuela.backend.feedback.entity.PlatformFeedback;
import com.red_escuela.backend.feedback.entity.PlatformFeedbackAttachment;
import com.red_escuela.backend.feedback.exception.PlatformFeedbackEntryNotFoundException;
import com.red_escuela.backend.feedback.repository.PlatformFeedbackAttachmentRepository;
import com.red_escuela.backend.feedback.repository.PlatformFeedbackRepository;
import com.red_escuela.backend.platform.api.InstituteDirectory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class PlatformFeedbackDetailReader {

    private static final TypeReference<List<ExpectedFeedbackAttachment>> EXPECTED_ATTACHMENTS = new TypeReference<>() {
    };
    private static final TypeReference<List<FeedbackRecentError>> RECENT_ERRORS = new TypeReference<>() {
    };

    private final PlatformFeedbackRepository platformFeedbackRepository;
    private final PlatformFeedbackAttachmentRepository platformFeedbackAttachmentRepository;
    private final PlatformFeedbackNoteReader platformFeedbackNoteReader;
    private final InstituteDirectory instituteDirectory;
    private final ObjectMapper objectMapper;

    public PlatformFeedbackDetailReader(PlatformFeedbackRepository platformFeedbackRepository,
                                        PlatformFeedbackAttachmentRepository platformFeedbackAttachmentRepository,
                                        PlatformFeedbackNoteReader platformFeedbackNoteReader, InstituteDirectory instituteDirectory,
                                        ObjectMapper objectMapper) {
        this.platformFeedbackRepository = platformFeedbackRepository;
        this.platformFeedbackAttachmentRepository = platformFeedbackAttachmentRepository;
        this.platformFeedbackNoteReader = platformFeedbackNoteReader;
        this.instituteDirectory = instituteDirectory;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public PlatformFeedbackDetail readDetail(UUID feedbackId) {
        PlatformFeedback feedback = platformFeedbackRepository.findById(feedbackId).orElseThrow(PlatformFeedbackEntryNotFoundException::new);
        PlatformFeedbackInstitutes institutes = PlatformFeedbackInstitutes.of(instituteDirectory.listInstitutes());
        Long instituteId = feedback.getInstituteId();
        FeedbackClientContext clientContext = objectMapper.readValue(feedback.getClientContext(), FeedbackClientContext.class);
        List<FeedbackRecentError> recentErrors = objectMapper.readValue(feedback.getRecentErrors(), RECENT_ERRORS);
        return new PlatformFeedbackDetail(feedback.getId(), instituteId, institutes.nameOf(instituteId), institutes.environmentOf(instituteId),
                feedback.getStatus(), feedback.getTitle(), feedback.getDetail(), feedback.getActiveRole(), feedback.isAboutScreen(),
                feedback.getScreenPattern(), feedback.getScreenName(), feedback.getReporterName(), feedback.getReporterEmail(), clientContext,
                recentErrors, feedback.getAppVersion(), feedback.getBackendVersion(), feedback.getSubmittedAt(), feedback.getReceivedAt(),
                feedback.getStatusChangedAt(), attachmentViewsOf(feedback), platformFeedbackNoteReader.readNotesOf(feedbackId));
    }

    private List<PlatformFeedbackAttachmentView> attachmentViewsOf(PlatformFeedback feedback) {
        List<ExpectedFeedbackAttachment> expected = objectMapper.readValue(feedback.getExpectedAttachments(), EXPECTED_ATTACHMENTS);
        Set<Integer> uploadedPositions = platformFeedbackAttachmentRepository.findByFeedbackIdOrderByPosition(feedback.getId()).stream()
                .map(PlatformFeedbackAttachment::getPosition)
                .map(Short::intValue)
                .collect(Collectors.toSet());
        return expected.stream()
                .sorted(Comparator.comparingInt(ExpectedFeedbackAttachment::position))
                .map(attachment -> new PlatformFeedbackAttachmentView(attachment.position(), attachment.contentType(), attachment.sizeBytes(),
                        uploadedPositions.contains(attachment.position())))
                .toList();
    }
}
