package com.red_escuela.backend.announcement.specialist;

import com.red_escuela.backend.announcement.entity.AnnouncementRecipient;
import com.red_escuela.backend.announcement.repository.AnnouncementRecipientRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class AnnouncementRecipientReader {

    public record RecipientSummary(Long studentId, String file, String fullName, LocalDateTime readAt) {
    }

    private final AnnouncementRecipientRepository recipientRepository;

    public AnnouncementRecipientReader(AnnouncementRecipientRepository recipientRepository) {
        this.recipientRepository = recipientRepository;
    }

    @Transactional(readOnly = true)
    public RecipientSummaryPage listRecipients(Long announcementId, String likePattern, Pageable pageable) {
        Page<AnnouncementRecipient> page = recipientRepository.findPageByAnnouncementIdAndSearch(
                announcementId, likePattern, pageable);
        List<RecipientSummary> items = page.getContent().stream()
                .map(recipient -> new RecipientSummary(
                        recipient.getStudent().getId(),
                        recipient.getStudent().getPerson().getFile(),
                        recipient.getStudent().getPerson().getName() + " " + recipient.getStudent().getPerson().getLastname(),
                        recipient.getReadAt()))
                .toList();
        return new RecipientSummaryPage(items, page.getTotalElements());
    }
}
