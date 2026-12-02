package com.red_escuela.backend.announcement.specialist;

import java.util.List;

public record RecipientSummaryPage(List<AnnouncementRecipientReader.RecipientSummary> items, long totalElements) {
}
