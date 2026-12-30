package com.red_escuela.backend.feedback.policy;

import com.red_escuela.backend.feedback.domain.ExpectedFeedbackAttachment;
import com.red_escuela.backend.feedback.domain.FeedbackIngest;
import com.red_escuela.backend.platform.model.MessageRejectedException;
import com.red_escuela.backend.platform.model.MessageRejectionReason;
import tools.jackson.databind.JsonNode;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

public final class FeedbackIngestPolicy {

    private static final int REPORTER_NAME_MAX = 120;
    private static final int REPORTER_EMAIL_MAX = 254;
    private static final int ACTIVE_ROLE_MAX = 30;
    private static final int SCREEN_PATTERN_MAX = 200;
    private static final int SCREEN_NAME_MAX = 160;
    private static final int VERSION_MAX = 40;
    private static final int MAX_RECENT_ERRORS = 5;
    private static final Set<String> IMAGE_TYPES = Set.of("image/jpeg", "image/png");
    private static final Pattern SHA256 = Pattern.compile("^[0-9a-f]{64}$");
    private static final Map<String, Integer> CONTEXT_TEXT_FIELDS = Map.of("viewport", 20, "theme", 10, "browser", 60);
    private static final Set<String> CONTEXT_NUMBER_FIELDS = Set.of("dpr");
    private static final Set<String> CONTEXT_FLAG_FIELDS = Set.of("pwa", "online");
    private static final Map<String, Integer> ERROR_TEXT_FIELDS = Map.of("at", 40, "scope", 40, "name", 80, "message", 300, "code", 80, "requestId", 64);
    private static final Set<String> ERROR_NUMBER_FIELDS = Set.of("status");

    private FeedbackIngestPolicy() {
    }

    public static FeedbackIngest requireValidIngest(JsonNode payload) {
        if (payload == null || !payload.isObject()) {
            throw invalidSchema();
        }
        boolean aboutScreen = requiredFlag(payload, "aboutScreen");
        String screenPattern = optionalText(payload, "screenPattern", SCREEN_PATTERN_MAX, false);
        String screenName = optionalText(payload, "screenName", SCREEN_NAME_MAX, false);
        boolean bothScreenFieldsPresent = screenPattern != null && screenName != null;
        boolean noScreenFieldPresent = screenPattern == null && screenName == null;
        if (aboutScreen ? !bothScreenFieldsPresent : !noScreenFieldPresent) {
            throw invalidSchema();
        }
        return new FeedbackIngest(
                requiredInstant(payload, "submittedAt"),
                requiredText(payload, "activeRole", ACTIVE_ROLE_MAX, false),
                requiredText(payload, "reporterName", REPORTER_NAME_MAX, false),
                requiredStringAllowingBlank(payload, "reporterEmail", REPORTER_EMAIL_MAX),
                requiredText(payload, "title", FeedbackSubmissionPolicy.TITLE_MAX, false),
                requiredText(payload, "detail", FeedbackSubmissionPolicy.DETAIL_MAX, true),
                aboutScreen,
                screenPattern,
                screenName,
                optionalText(payload, "appVersion", VERSION_MAX, false),
                optionalText(payload, "backendVersion", VERSION_MAX, false),
                validContext(payload.get("clientContext")).toString(),
                validRecentErrors(payload.get("recentErrors")).toString(),
                validAttachments(payload.get("attachments")));
    }

    private static JsonNode validContext(JsonNode clientContext) {
        if (clientContext == null || !clientContext.isObject()) {
            throw invalidSchema();
        }
        for (String field : clientContext.propertyNames()) {
            requireKnownField(clientContext.get(field), field, CONTEXT_TEXT_FIELDS, CONTEXT_NUMBER_FIELDS, CONTEXT_FLAG_FIELDS);
        }
        return clientContext;
    }

    private static JsonNode validRecentErrors(JsonNode recentErrors) {
        if (recentErrors == null || !recentErrors.isArray() || recentErrors.size() > MAX_RECENT_ERRORS) {
            throw invalidSchema();
        }
        for (JsonNode recentError : recentErrors) {
            requireValidRecentError(recentError);
        }
        return recentErrors;
    }

    private static void requireValidRecentError(JsonNode recentError) {
        if (!recentError.isObject()) {
            throw invalidSchema();
        }
        for (String field : recentError.propertyNames()) {
            requireKnownField(recentError.get(field), field, ERROR_TEXT_FIELDS, ERROR_NUMBER_FIELDS, Set.of());
        }
    }

    private static void requireKnownField(JsonNode value, String field, Map<String, Integer> textFields, Set<String> numberFields, Set<String> flagFields) {
        if (value.isNull()) {
            return;
        }
        boolean validText = textFields.containsKey(field) && value.isString() && value.asString().length() <= textFields.get(field);
        boolean validNumber = numberFields.contains(field) && value.isInt();
        boolean validFlag = flagFields.contains(field) && value.isBoolean();
        if (!validText && !validNumber && !validFlag) {
            throw invalidSchema();
        }
    }

    private static List<ExpectedFeedbackAttachment> validAttachments(JsonNode attachments) {
        if (attachments == null || !attachments.isArray() || attachments.size() > FeedbackSubmissionPolicy.MAX_IMAGES) {
            throw invalidSchema();
        }
        Set<Integer> positions = new HashSet<>();
        List<ExpectedFeedbackAttachment> expected = new ArrayList<>();
        for (JsonNode attachment : attachments) {
            ExpectedFeedbackAttachment expectedAttachment = validAttachment(attachment);
            if (!positions.add(expectedAttachment.position())) {
                throw invalidSchema();
            }
            expected.add(expectedAttachment);
        }
        return expected;
    }

    private static ExpectedFeedbackAttachment validAttachment(JsonNode attachment) {
        if (!attachment.isObject()) {
            throw invalidSchema();
        }
        int position = requiredInt(attachment, "position");
        int sizeBytes = requiredInt(attachment, "sizeBytes");
        String contentType = requiredStringAllowingBlank(attachment, "contentType", 20);
        String sha256 = requiredStringAllowingBlank(attachment, "sha256", 64);
        boolean validPosition = position >= 1 && position <= FeedbackSubmissionPolicy.MAX_IMAGES;
        boolean validSize = sizeBytes >= 1 && sizeBytes <= FeedbackSubmissionPolicy.MAX_IMAGE_BYTES;
        if (!validPosition || !validSize || !IMAGE_TYPES.contains(contentType) || !SHA256.matcher(sha256).matches()) {
            throw invalidSchema();
        }
        return new ExpectedFeedbackAttachment(position, contentType, sizeBytes, sha256);
    }

    private static boolean requiredFlag(JsonNode parent, String field) {
        JsonNode value = parent.get(field);
        if (value == null || !value.isBoolean()) {
            throw invalidSchema();
        }
        return value.asBoolean();
    }

    private static int requiredInt(JsonNode parent, String field) {
        JsonNode value = parent.get(field);
        if (value == null || !value.isInt()) {
            throw invalidSchema();
        }
        return value.asInt();
    }

    private static Instant requiredInstant(JsonNode parent, String field) {
        String raw = requiredStringAllowingBlank(parent, field, 40);
        try {
            return Instant.parse(raw);
        } catch (DateTimeParseException notAnInstant) {
            throw invalidSchema();
        }
    }

    private static String requiredStringAllowingBlank(JsonNode parent, String field, int max) {
        JsonNode value = parent.get(field);
        if (value == null || !value.isString()) {
            throw invalidSchema();
        }
        return truncated(value.asString().strip(), max);
    }

    private static String requiredText(JsonNode parent, String field, int max, boolean multiline) {
        JsonNode value = parent.get(field);
        if (value == null || !value.isString()) {
            throw invalidSchema();
        }
        String normalized = normalized(value.asString(), max, multiline);
        if (normalized.isEmpty()) {
            throw invalidSchema();
        }
        return normalized;
    }

    private static String optionalText(JsonNode parent, String field, int max, boolean multiline) {
        JsonNode value = parent.get(field);
        if (value == null || value.isNull()) {
            return null;
        }
        if (!value.isString()) {
            throw invalidSchema();
        }
        String normalized = normalized(value.asString(), max, multiline);
        return normalized.isEmpty() ? null : normalized;
    }

    private static String normalized(String raw, int max, boolean multiline) {
        StringBuilder withoutControls = new StringBuilder();
        raw.codePoints()
                .filter(codePoint -> !Character.isISOControl(codePoint) || (multiline && isLineOrTab(codePoint)))
                .forEach(withoutControls::appendCodePoint);
        return truncated(withoutControls.toString().strip(), max);
    }

    private static String truncated(String text, int max) {
        if (text.codePointCount(0, text.length()) <= max) {
            return text;
        }
        return text.substring(0, text.offsetByCodePoints(0, max));
    }

    private static boolean isLineOrTab(int codePoint) {
        return codePoint == '\n' || codePoint == '\r' || codePoint == '\t';
    }

    private static MessageRejectedException invalidSchema() {
        return new MessageRejectedException(MessageRejectionReason.INVALID_SCHEMA);
    }
}
