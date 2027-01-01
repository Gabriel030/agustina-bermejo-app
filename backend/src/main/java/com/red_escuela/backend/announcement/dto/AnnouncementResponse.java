package com.red_escuela.backend.announcement.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.red_escuela.backend.announcement.entity.Announcement;
import com.red_escuela.backend.announcement.specialist.AnnouncementReadCounter;
import com.red_escuela.backend.announcement.specialist.StaffAnnouncementListing;
import com.red_escuela.backend.announcement.entity.AnnouncementCategory;
import com.red_escuela.backend.announcement.entity.AnnouncementStatus;
import com.red_escuela.backend.announcement.entity.SectionType;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record AnnouncementResponse(
        Long id,
        SectionType sectionType,
        Long sectionId,
        String title,
        String body,
        AnnouncementCategory category,
        boolean urgent,
        @Schema(nullable = true) LocalDate expiresAt,
        String audienceLabel,
        AnnouncementStatus status,
        @Schema(nullable = true) LocalDateTime scheduledFor,
        @Schema(nullable = true) LocalDateTime sentAt,
        String createdBy,
        LocalDateTime createdAt,
        @Schema(nullable = true) LocalDateTime updatedAt,
        long recipientCount,
        long readCount,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) boolean readTracked,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Boolean modifiable) {

    public static List<AnnouncementResponse> fromListing(StaffAnnouncementListing listing) {
        return listing.announcements().stream()
                .map(announcement -> {
                    AnnouncementReadCounter.ReadCount count = listing.counts().get(announcement.getId());
                    AnnouncementResponse response = count == null
                            ? from(announcement, 0, 0)
                            : from(announcement, count.recipientCount(), count.readCount());
                    return response.withModifiable(listing.modifiableIds().contains(announcement.getId()));
                })
                .toList();
    }

    public static AnnouncementResponse from(Announcement announcement, long recipientCount, long readCount) {
        return new AnnouncementResponse(
                announcement.getId(),
                announcement.getSectionType(),
                announcement.getSectionId(),
                announcement.getTitle(),
                announcement.getBody(),
                announcement.getCategory(),
                announcement.isUrgent(),
                announcement.getExpiresAt(),
                announcement.getAudienceLabel(),
                announcement.getStatus(),
                announcement.getScheduledFor(),
                announcement.getSentAt(),
                announcement.getCreatedBy().getName() + " " + announcement.getCreatedBy().getLastname(),
                announcement.getCreatedAt(),
                announcement.getUpdatedAt(),
                recipientCount,
                readCount,
                announcement.isReadTracked(),
                null);
    }

    private AnnouncementResponse withModifiable(boolean value) {
        return new AnnouncementResponse(id, sectionType, sectionId, title, body, category, urgent, expiresAt,
                audienceLabel, status, scheduledFor, sentAt, createdBy, createdAt, updatedAt, recipientCount,
                readCount, readTracked, value);
    }
}
