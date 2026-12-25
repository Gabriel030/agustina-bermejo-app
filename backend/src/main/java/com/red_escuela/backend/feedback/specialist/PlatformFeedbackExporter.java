package com.red_escuela.backend.feedback.specialist;

import com.red_escuela.backend.feedback.domain.PlatformFeedbackCsvExport;
import com.red_escuela.backend.feedback.domain.PlatformFeedbackExportRow;
import com.red_escuela.backend.feedback.domain.PlatformFeedbackFilter;
import com.red_escuela.backend.feedback.domain.PlatformFeedbackInstitutes;
import com.red_escuela.backend.feedback.domain.PlatformFeedbackSort;
import com.red_escuela.backend.feedback.entity.PlatformFeedback;
import com.red_escuela.backend.feedback.policy.PlatformFeedbackCsvWriter;
import com.red_escuela.backend.feedback.policy.PlatformFeedbackExportPolicy;
import com.red_escuela.backend.platform.api.InstituteDirectory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class PlatformFeedbackExporter {

    private final PlatformFeedbackFinder platformFeedbackFinder;
    private final PlatformFeedbackAuditRecorder platformFeedbackAuditRecorder;
    private final InstituteDirectory instituteDirectory;

    public PlatformFeedbackExporter(PlatformFeedbackFinder platformFeedbackFinder, PlatformFeedbackAuditRecorder platformFeedbackAuditRecorder,
                                    InstituteDirectory instituteDirectory) {
        this.platformFeedbackFinder = platformFeedbackFinder;
        this.platformFeedbackAuditRecorder = platformFeedbackAuditRecorder;
        this.instituteDirectory = instituteDirectory;
    }

    @Transactional
    public PlatformFeedbackCsvExport exportCsv(PlatformFeedbackFilter filter) {
        PlatformFeedbackInstitutes institutes = PlatformFeedbackInstitutes.of(instituteDirectory.listInstitutes());
        Page<PlatformFeedback> found = platformFeedbackFinder.findPage(filter, institutes, PlatformFeedbackSort.newestFirst(), 0, PlatformFeedbackExportPolicy.MAX_ROWS);
        List<PlatformFeedbackExportRow> rows = found.getContent().stream()
                .map(feedback -> rowOf(feedback, institutes))
                .toList();
        platformFeedbackAuditRecorder.recordExport(rows.size());
        return new PlatformFeedbackCsvExport(PlatformFeedbackCsvWriter.write(rows), rows.size(), found.getTotalElements() > rows.size());
    }

    private static PlatformFeedbackExportRow rowOf(PlatformFeedback feedback, PlatformFeedbackInstitutes institutes) {
        Long instituteId = feedback.getInstituteId();
        return new PlatformFeedbackExportRow(feedback.getId(), institutes.nameOf(instituteId), institutes.environmentOf(instituteId), feedback.getStatus(),
                feedback.getSubmittedAt(), feedback.getActiveRole(), feedback.getScreenName(), feedback.getScreenPattern(), feedback.getTitle(),
                feedback.getDetail(), feedback.getReporterName(), feedback.getReporterEmail(), feedback.getAppVersion(), feedback.getBackendVersion());
    }
}
