package com.red_escuela.backend.enrollment.dto;

import java.util.List;

public record ProgramWaitlistSummaryResponse(long waiting, List<Long> sectionIds) {
}
