package com.red_escuela.backend.feedback.usecase.inbox;

import com.red_escuela.backend.feedback.domain.PlatformFeedbackCsvExport;
import com.red_escuela.backend.feedback.domain.PlatformFeedbackFilter;

public interface ExportPlatformFeedbackUseCase {
    PlatformFeedbackCsvExport exportPlatformFeedback(PlatformFeedbackFilter filter);
}
