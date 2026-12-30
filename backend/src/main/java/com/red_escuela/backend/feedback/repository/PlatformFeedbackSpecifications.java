package com.red_escuela.backend.feedback.repository;

import com.red_escuela.backend.feedback.domain.PlatformFeedbackFilter;
import com.red_escuela.backend.feedback.entity.PlatformFeedback;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.time.ZoneId;
import java.util.Collection;
import java.util.Locale;
import java.util.Optional;

public final class PlatformFeedbackSpecifications {

    private static final char LIKE_ESCAPE = '\\';

    private PlatformFeedbackSpecifications() {
    }

    public static Specification<PlatformFeedback> matching(PlatformFeedbackFilter filter, ZoneId zone) {
        Specification<PlatformFeedback> specification = (root, query, builder) -> builder.conjunction();
        if (filter.status() != null) {
            specification = specification.and((root, query, builder) -> builder.equal(root.get("status"), filter.status()));
        }
        if (filter.instituteId() != null) {
            specification = specification.and((root, query, builder) -> builder.equal(root.get("instituteId"), filter.instituteId()));
        }
        if (hasText(filter.role())) {
            specification = specification.and((root, query, builder) -> builder.equal(root.get("activeRole"), filter.role().strip()));
        }
        if (hasText(filter.screenPattern())) {
            specification = specification.and((root, query, builder) -> builder.equal(root.get("screenPattern"), filter.screenPattern().strip()));
        }
        if (filter.from() != null) {
            Instant start = filter.from().atStartOfDay(zone).toInstant();
            specification = specification.and((root, query, builder) -> builder.greaterThanOrEqualTo(root.<Instant>get("submittedAt"), start));
        }
        if (filter.to() != null) {
            Instant endExclusive = filter.to().plusDays(1).atStartOfDay(zone).toInstant();
            specification = specification.and((root, query, builder) -> builder.lessThan(root.<Instant>get("submittedAt"), endExclusive));
        }
        if (hasText(filter.text())) {
            specification = specification.and(withTitleOrDetailContaining(filter.text().strip()));
        }
        return specification;
    }

    public static Specification<PlatformFeedback> withInstituteIn(Collection<Long> instituteIds) {
        if (instituteIds.isEmpty()) {
            return (root, query, builder) -> builder.disjunction();
        }
        return (root, query, builder) -> root.get("instituteId").in(instituteIds);
    }

    private static Specification<PlatformFeedback> withTitleOrDetailContaining(String text) {
        String pattern = "%" + escapeLike(text.toLowerCase(Locale.ROOT)) + "%";
        return (root, query, builder) -> builder.or(
                builder.like(builder.lower(root.get("title")), pattern, LIKE_ESCAPE),
                builder.like(builder.lower(root.get("detail")), pattern, LIKE_ESCAPE));
    }

    private static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private static boolean hasText(String value) {
        return Optional.ofNullable(value).map(String::isBlank).map(blank -> !blank).orElse(false);
    }
}
