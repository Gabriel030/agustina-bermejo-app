package com.red_escuela.backend.feedback.policy;

import com.red_escuela.backend.feedback.domain.FeedbackClientContext;
import com.red_escuela.backend.feedback.domain.FeedbackDraft;
import com.red_escuela.backend.feedback.domain.FeedbackRecentError;
import com.red_escuela.backend.feedback.domain.FeedbackSubmitter;
import com.red_escuela.backend.feedback.dto.SubmitFeedbackRequest;
import com.red_escuela.backend.feedback.exception.FeedbackAttachmentTooLargeException;
import com.red_escuela.backend.feedback.exception.FeedbackInvalidException;
import com.red_escuela.backend.feedback.exception.FeedbackTooManyAttachmentsException;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

public final class FeedbackSubmissionPolicy {
    public static final int TITLE_MIN = 3;
    public static final int TITLE_MAX = 120;
    public static final int DETAIL_MIN = 10;
    public static final int DETAIL_MAX = 4000;
    public static final int MAX_IMAGES = 3;
    public static final long MAX_IMAGE_BYTES = 5L * 1024 * 1024;
    public static final long MAX_TOTAL_BYTES = 10L * 1024 * 1024;

    private static final int ACTIVE_ROLE_MAX = 30;
    private static final int SCREEN_PATTERN_MAX = 200;
    private static final int SCREEN_NAME_MAX = 160;
    private static final int MAX_RECENT_ERRORS = 5;
    private static final int MAX_DEVICE_PIXEL_RATIO = 10;
    private static final int MIN_HTTP_STATUS = 100;
    private static final int MAX_HTTP_STATUS = 599;

    private FeedbackSubmissionPolicy() {
    }

    public static FeedbackDraft requireValidDraft(SubmitFeedbackRequest request, FeedbackSubmitter submitter, List<Long> imageSizes) {
        requireValidImages(imageSizes);
        String title = requireText(request.title(), "title", TITLE_MIN, TITLE_MAX, false);
        String detail = requireText(request.detail(), "detail", DETAIL_MIN, DETAIL_MAX, true);
        String activeRole = requireActiveRoleOf(request.activeRole(), submitter);
        boolean aboutScreen = requireAboutScreen(request.aboutScreen());
        String screenPattern = requireScreenPattern(request.screenPattern(), aboutScreen);
        String screenName = requireScreenName(request.screenName(), aboutScreen);
        FeedbackClientContext clientContext = requireValidContext(request.clientContext());
        List<FeedbackRecentError> recentErrors = requireValidRecentErrors(request.recentErrors());
        return new FeedbackDraft(title, detail, activeRole, aboutScreen, screenPattern, screenName, clientContext, recentErrors);
    }

    private static void requireValidImages(List<Long> imageSizes) {
        if (imageSizes.size() > MAX_IMAGES) {
            throw new FeedbackTooManyAttachmentsException();
        }
        boolean someImageIsTooLarge = imageSizes.stream().anyMatch(size -> size > MAX_IMAGE_BYTES);
        long totalBytes = imageSizes.stream().mapToLong(Long::longValue).sum();
        if (someImageIsTooLarge || totalBytes > MAX_TOTAL_BYTES) {
            throw new FeedbackAttachmentTooLargeException();
        }
    }

    private static String requireText(String value, String field, int min, int max, boolean multiline) {
        if (value == null || containsForbiddenControl(value, multiline)) {
            throw FeedbackInvalidException.ofField(field);
        }
        String normalized = value.replace("\r\n", "\n").trim();
        if (normalized.length() < min || normalized.length() > max) {
            throw FeedbackInvalidException.ofField(field);
        }
        return normalized;
    }

    private static String requireActiveRoleOf(String activeRole, FeedbackSubmitter submitter) {
        if (activeRole == null || activeRole.isBlank() || activeRole.length() > ACTIVE_ROLE_MAX || !submitter.holdsRole(activeRole.trim())) {
            throw FeedbackInvalidException.ofField("activeRole");
        }
        return activeRole.trim().toLowerCase(Locale.ROOT);
    }

    private static boolean requireAboutScreen(Boolean aboutScreen) {
        if (aboutScreen == null) {
            throw FeedbackInvalidException.ofField("aboutScreen");
        }
        return aboutScreen;
    }

    private static String requireScreenPattern(String screenPattern, boolean aboutScreen) {
        if (!aboutScreen) {
            requireAbsent(screenPattern, "screenPattern");
            return null;
        }
        boolean wellFormed = screenPattern != null && screenPattern.startsWith("/") && screenPattern.length() <= SCREEN_PATTERN_MAX
                && screenPattern.chars().noneMatch(character -> character == '?' || character == '#'
                || Character.isWhitespace(character) || Character.isISOControl(character));
        if (!wellFormed) {
            throw FeedbackInvalidException.ofField("screenPattern");
        }
        return screenPattern;
    }

    private static String requireScreenName(String screenName, boolean aboutScreen) {
        if (!aboutScreen) {
            requireAbsent(screenName, "screenName");
            return null;
        }
        return requireText(screenName, "screenName", 1, SCREEN_NAME_MAX, false);
    }

    private static void requireAbsent(String value, String field) {
        if (value != null && !value.isBlank()) {
            throw FeedbackInvalidException.ofField(field);
        }
    }

    private static FeedbackClientContext requireValidContext(FeedbackClientContext clientContext) {
        FeedbackClientContext context = Optional.ofNullable(clientContext).orElseGet(FeedbackClientContext::empty);
        Integer devicePixelRatio = context.dpr();
        if (devicePixelRatio != null && (devicePixelRatio < 1 || devicePixelRatio > MAX_DEVICE_PIXEL_RATIO)) {
            throw FeedbackInvalidException.ofField("clientContext.dpr");
        }
        return new FeedbackClientContext(
                optionalText(context.viewport(), "clientContext.viewport", 20),
                devicePixelRatio,
                context.pwa(),
                optionalText(context.theme(), "clientContext.theme", 10),
                context.online(),
                optionalText(context.browser(), "clientContext.browser", 60),
                optionalText(context.appVersion(), "clientContext.appVersion", 40));
    }

    private static List<FeedbackRecentError> requireValidRecentErrors(List<FeedbackRecentError> recentErrors) {
        List<FeedbackRecentError> errors = Optional.ofNullable(recentErrors).orElseGet(List::of);
        if (errors.size() > MAX_RECENT_ERRORS) {
            throw FeedbackInvalidException.ofField("recentErrors");
        }
        return errors.stream().map(FeedbackSubmissionPolicy::requireValidRecentError).toList();
    }

    private static FeedbackRecentError requireValidRecentError(FeedbackRecentError recentError) {
        if (recentError == null) {
            throw FeedbackInvalidException.ofField("recentErrors");
        }
        Integer status = recentError.status();
        if (status != null && (status < MIN_HTTP_STATUS || status > MAX_HTTP_STATUS)) {
            throw FeedbackInvalidException.ofField("recentErrors.status");
        }
        return new FeedbackRecentError(
                optionalText(recentError.at(), "recentErrors.at", 40),
                optionalText(recentError.scope(), "recentErrors.scope", 40),
                optionalText(recentError.name(), "recentErrors.name", 80),
                optionalText(recentError.message(), "recentErrors.message", 300),
                status,
                optionalText(recentError.code(), "recentErrors.code", 80),
                optionalText(recentError.requestId(), "recentErrors.requestId", 64));
    }

    private static String optionalText(String value, String field, int max) {
        if (value == null) {
            return null;
        }
        return requireText(value, field, 0, max, false);
    }

    private static boolean containsForbiddenControl(String value, boolean multiline) {
        return value.chars().anyMatch(character -> Character.isISOControl(character) && !(multiline && isLineOrTab(character)));
    }

    private static boolean isLineOrTab(int character) {
        return character == '\n' || character == '\r' || character == '\t';
    }
}
