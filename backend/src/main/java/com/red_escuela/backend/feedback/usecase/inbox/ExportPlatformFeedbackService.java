package com.red_escuela.backend.feedback.usecase.inbox;

import com.red_escuela.backend.feedback.domain.PlatformFeedbackCsvExport;
import com.red_escuela.backend.feedback.domain.PlatformFeedbackFilter;
import com.red_escuela.backend.feedback.specialist.PlatformFeedbackExporter;
import com.red_escuela.backend.shared.UseCase;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

@UseCase
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class ExportPlatformFeedbackService implements ExportPlatformFeedbackUseCase {

    private final PlatformFeedbackExporter platformFeedbackExporter;

    public ExportPlatformFeedbackService(PlatformFeedbackExporter platformFeedbackExporter) {
        this.platformFeedbackExporter = platformFeedbackExporter;
    }

    @Override
    public PlatformFeedbackCsvExport exportPlatformFeedback(PlatformFeedbackFilter filter) {
        return platformFeedbackExporter.exportCsv(filter);
    }
}
