package com.red_escuela.backend.announcement.dto;

import java.util.List;

public record AnnouncementRecipientPage(List<AnnouncementRecipientResponse> items, long totalElements) {
}
