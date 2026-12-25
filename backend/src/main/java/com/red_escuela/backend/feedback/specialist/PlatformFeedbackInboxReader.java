package com.red_escuela.backend.feedback.specialist;

import com.red_escuela.backend.feedback.domain.PlatformFeedbackFacets;
import com.red_escuela.backend.feedback.domain.PlatformFeedbackFilter;
import com.red_escuela.backend.feedback.domain.PlatformFeedbackInbox;
import com.red_escuela.backend.feedback.domain.PlatformFeedbackInstituteFacet;
import com.red_escuela.backend.feedback.domain.PlatformFeedbackInstitutes;
import com.red_escuela.backend.feedback.domain.PlatformFeedbackQuery;
import com.red_escuela.backend.feedback.domain.PlatformFeedbackScreenFacet;
import com.red_escuela.backend.feedback.domain.PlatformFeedbackStatus;
import com.red_escuela.backend.feedback.domain.PlatformFeedbackSummary;
import com.red_escuela.backend.feedback.entity.PlatformFeedback;
import com.red_escuela.backend.feedback.repository.PlatformFeedbackRepository;
import com.red_escuela.backend.platform.api.InstituteDirectory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Component
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class PlatformFeedbackInboxReader {

    private final PlatformFeedbackFinder platformFeedbackFinder;
    private final PlatformFeedbackRepository platformFeedbackRepository;
    private final InstituteDirectory instituteDirectory;

    public PlatformFeedbackInboxReader(PlatformFeedbackFinder platformFeedbackFinder, PlatformFeedbackRepository platformFeedbackRepository,
                                       InstituteDirectory instituteDirectory) {
        this.platformFeedbackFinder = platformFeedbackFinder;
        this.platformFeedbackRepository = platformFeedbackRepository;
        this.instituteDirectory = instituteDirectory;
    }

    @Transactional(readOnly = true)
    public PlatformFeedbackInbox readInbox(PlatformFeedbackQuery query) {
        PlatformFeedbackInstitutes institutes = PlatformFeedbackInstitutes.of(instituteDirectory.listInstitutes());
        Page<PlatformFeedback> found = platformFeedbackFinder.findPage(query.filter(), institutes, query.sort(), query.page(), query.size());
        List<PlatformFeedbackSummary> items = found.getContent().stream()
                .map(feedback -> summaryOf(feedback, institutes))
                .toList();
        return new PlatformFeedbackInbox(items, query.page(), query.size(), found.getTotalPages(), found.getTotalElements(),
                countsByStatus(query.filter(), institutes), facetsOf(institutes));
    }

    private Map<PlatformFeedbackStatus, Long> countsByStatus(PlatformFeedbackFilter filter, PlatformFeedbackInstitutes institutes) {
        PlatformFeedbackFilter ignoringStatus = filter.withoutStatus();
        Map<PlatformFeedbackStatus, Long> counts = new EnumMap<>(PlatformFeedbackStatus.class);
        for (PlatformFeedbackStatus status : PlatformFeedbackStatus.values()) {
            counts.put(status, platformFeedbackFinder.countMatching(ignoringStatus.withStatus(status), institutes));
        }
        return counts;
    }

    private PlatformFeedbackFacets facetsOf(PlatformFeedbackInstitutes institutes) {
        List<PlatformFeedbackScreenFacet> screens = platformFeedbackRepository.findScreenFacets().stream()
                .sorted(Comparator.comparing(PlatformFeedbackScreenFacet::name).thenComparing(PlatformFeedbackScreenFacet::pattern))
                .toList();
        List<Long> instituteIds = platformFeedbackRepository.findDistinctInstituteIds();
        List<PlatformFeedbackInstituteFacet> instituteFacets = instituteIds.stream()
                .map(instituteId -> new PlatformFeedbackInstituteFacet(instituteId, institutes.nameOf(instituteId)))
                .sorted(Comparator.comparing(PlatformFeedbackInstituteFacet::name))
                .toList();
        List<String> environments = instituteIds.stream()
                .map(institutes::environmentOf)
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .toList();
        return new PlatformFeedbackFacets(screens, instituteFacets, environments, platformFeedbackRepository.findDistinctActiveRoles());
    }

    private static PlatformFeedbackSummary summaryOf(PlatformFeedback feedback, PlatformFeedbackInstitutes institutes) {
        Long instituteId = feedback.getInstituteId();
        return new PlatformFeedbackSummary(feedback.getId(), instituteId, institutes.nameOf(instituteId), institutes.environmentOf(instituteId),
                feedback.getStatus(), feedback.getTitle(), feedback.getActiveRole(), feedback.isAboutScreen(), feedback.getScreenPattern(),
                feedback.getScreenName(), feedback.getSubmittedAt());
    }
}
