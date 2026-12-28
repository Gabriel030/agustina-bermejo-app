package com.red_escuela.backend.feedback.specialist;

import com.red_escuela.backend.feedback.domain.FeedbackClientContext;
import com.red_escuela.backend.feedback.domain.FeedbackDraft;
import com.red_escuela.backend.feedback.domain.FeedbackRecentError;
import com.red_escuela.backend.feedback.domain.FeedbackSubmitter;
import com.red_escuela.backend.feedback.entity.FeedbackAttachment;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Component
public class FeedbackPayloadMapper {

    private final ObjectMapper objectMapper;
    private final String backendVersion;

    public FeedbackPayloadMapper(ObjectMapper objectMapper, @Value("${info.app.version:unknown}") String backendVersion) {
        this.objectMapper = objectMapper;
        this.backendVersion = backendVersion;
    }

    public JsonNode toPayload(FeedbackDraft draft, FeedbackSubmitter submitter, Instant submittedAt, List<FeedbackAttachment> attachments) {
        FeedbackClientContext clientContext = Optional.ofNullable(draft.clientContext()).orElse(FeedbackClientContext.empty());
        ObjectNode payload = objectMapper.createObjectNode();
        payload.put("submittedAt", submittedAt.toString());
        payload.put("activeRole", draft.activeRole());
        payload.put("reporterName", submitter.reporterName());
        payload.put("reporterEmail", submitter.reporterEmail());
        payload.put("title", draft.title());
        payload.put("detail", draft.detail());
        payload.put("aboutScreen", draft.aboutScreen());
        putIfPresent(payload, "screenPattern", draft.screenPattern());
        putIfPresent(payload, "screenName", draft.screenName());
        putIfPresent(payload, "appVersion", clientContext.appVersion());
        payload.put("backendVersion", backendVersion);
        payload.set("clientContext", contextOf(clientContext));
        payload.set("recentErrors", recentErrorsOf(draft.recentErrors()));
        payload.set("attachments", attachmentsOf(attachments));
        return payload;
    }

    private ObjectNode contextOf(FeedbackClientContext clientContext) {
        ObjectNode context = objectMapper.createObjectNode();
        putIfPresent(context, "viewport", clientContext.viewport());
        putIfPresent(context, "dpr", clientContext.dpr());
        putIfPresent(context, "pwa", clientContext.pwa());
        putIfPresent(context, "theme", clientContext.theme());
        putIfPresent(context, "online", clientContext.online());
        putIfPresent(context, "browser", clientContext.browser());
        return context;
    }

    private ArrayNode recentErrorsOf(List<FeedbackRecentError> recentErrors) {
        ArrayNode errors = objectMapper.createArrayNode();
        Optional.ofNullable(recentErrors).orElse(List.of()).forEach(recentError -> errors.add(errorOf(recentError)));
        return errors;
    }

    private ObjectNode errorOf(FeedbackRecentError recentError) {
        ObjectNode error = objectMapper.createObjectNode();
        putIfPresent(error, "at", recentError.at());
        putIfPresent(error, "scope", recentError.scope());
        putIfPresent(error, "name", recentError.name());
        putIfPresent(error, "message", recentError.message());
        putIfPresent(error, "status", recentError.status());
        putIfPresent(error, "code", recentError.code());
        putIfPresent(error, "requestId", recentError.requestId());
        return error;
    }

    private ArrayNode attachmentsOf(List<FeedbackAttachment> attachments) {
        ArrayNode nodes = objectMapper.createArrayNode();
        attachments.forEach(attachment -> nodes.add(attachmentOf(attachment)));
        return nodes;
    }

    private ObjectNode attachmentOf(FeedbackAttachment attachment) {
        ObjectNode node = objectMapper.createObjectNode();
        node.put("position", attachment.getPosition());
        node.put("contentType", attachment.getContentType());
        node.put("sizeBytes", attachment.getSizeBytes());
        node.put("sha256", attachment.getSha256());
        return node;
    }

    private void putIfPresent(ObjectNode node, String name, Object value) {
        Optional.ofNullable(value).ifPresent(present -> node.set(name, objectMapper.valueToTree(present)));
    }
}
