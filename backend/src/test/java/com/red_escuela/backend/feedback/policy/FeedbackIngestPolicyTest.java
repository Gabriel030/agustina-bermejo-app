package com.red_escuela.backend.feedback.policy;

import com.red_escuela.backend.feedback.domain.FeedbackIngest;
import com.red_escuela.backend.platform.model.MessageRejectedException;
import com.red_escuela.backend.platform.model.MessageRejectionReason;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FeedbackIngestPolicyTest {

    private static final ObjectMapper MAPPER = JsonMapper.builder().build();
    private static final String SHA = "b".repeat(64);

    private static ObjectNode validPayload() {
        try {
            return (ObjectNode) MAPPER.readTree("""
                    {"submittedAt":"2026-12-21T14:03:11Z","activeRole":"docente","reporterName":"Ana Docente","reporterEmail":"ana@ejemplo.org",
                     "title":"No puedo cargar la nota","detail":"Al tocar Guardar se queda cargando.","aboutScreen":true,
                     "screenPattern":"/docente/comisiones/:id/notas","screenName":"Notas de la comisión","appVersion":"53.0.1","backendVersion":"53.0.1",
                     "clientContext":{"viewport":"390x840","dpr":3,"pwa":true,"theme":"dark","online":true,"browser":"Chrome 131"},
                     "recentErrors":[{"at":"2026-12-21T14:02:50Z","scope":"screen","name":"ApiError","message":"ApiError status=500","requestId":"abc"}],
                     "attachments":[{"position":1,"contentType":"image/png","sizeBytes":812345,"sha256":"%s"}]}
                    """.formatted(SHA));
        } catch (RuntimeException failure) {
            throw new IllegalStateException(failure);
        }
    }

    private static void assertInvalidSchema(JsonNode payload) {
        assertThatThrownBy(() -> FeedbackIngestPolicy.requireValidIngest(payload))
                .isInstanceOfSatisfying(MessageRejectedException.class, rejection -> assertThat(rejection.reason()).isEqualTo(MessageRejectionReason.INVALID_SCHEMA));
    }

    @Test
    void acceptsTheContractPayload() {
        FeedbackIngest ingest = FeedbackIngestPolicy.requireValidIngest(validPayload());

        assertThat(ingest.title()).isEqualTo("No puedo cargar la nota");
        assertThat(ingest.reporterEmail()).isEqualTo("ana@ejemplo.org");
        assertThat(ingest.aboutScreen()).isTrue();
        assertThat(ingest.attachments()).hasSize(1);
        assertThat(ingest.attachments().get(0).sha256()).isEqualTo(SHA);
        assertThat(ingest.clientContextJson()).contains("390x840");
    }

    @Test
    void rejectsUnknownClientContextKey() {
        ObjectNode payload = validPayload();
        ((ObjectNode) payload.get("clientContext")).put("userAgentFull", "Mozilla/5.0");

        assertInvalidSchema(payload);
    }

    @Test
    void rejectsUnknownRecentErrorKey() {
        ObjectNode payload = validPayload();
        ((ObjectNode) payload.get("recentErrors").get(0)).put("stack", "at x");

        assertInvalidSchema(payload);
    }

    @Test
    void rejectsMissingRequiredFields() {
        for (String field : new String[]{"submittedAt", "activeRole", "reporterName", "reporterEmail", "title", "detail", "aboutScreen", "clientContext", "recentErrors", "attachments"}) {
            ObjectNode payload = validPayload();
            payload.remove(field);
            assertInvalidSchema(payload);
        }
    }

    @Test
    void rejectsPayloadThatIsNotAnObject() {
        assertInvalidSchema(MAPPER.createArrayNode());
    }

    @Test
    void rejectsMoreThanThreeAttachmentsAndMoreThanFiveRecentErrors() {
        ObjectNode fourAttachments = validPayload();
        for (int position = 2; position <= 4; position++) {
            fourAttachments.withArray("attachments").add(MAPPER.createObjectNode().put("position", position).put("contentType", "image/png").put("sizeBytes", 10).put("sha256", SHA));
        }
        assertInvalidSchema(fourAttachments);
        ObjectNode sixErrors = validPayload();
        for (int index = 0; index < 5; index++) {
            sixErrors.withArray("recentErrors").add(MAPPER.createObjectNode().put("name", "e" + index));
        }
        assertInvalidSchema(sixErrors);
    }

    @Test
    void rejectsDuplicatedAttachmentPositionAndPositionOutOfRange() {
        ObjectNode duplicated = validPayload();
        duplicated.withArray("attachments").add(MAPPER.createObjectNode().put("position", 1).put("contentType", "image/png").put("sizeBytes", 10).put("sha256", SHA));
        assertInvalidSchema(duplicated);
        ObjectNode outOfRange = validPayload();
        ((ObjectNode) outOfRange.get("attachments").get(0)).put("position", 4);
        assertInvalidSchema(outOfRange);
    }

    @Test
    void rejectsAttachmentWithSvgTypeOversizeOrMalformedDigest() {
        ObjectNode svg = validPayload();
        ((ObjectNode) svg.get("attachments").get(0)).put("contentType", "image/svg+xml");
        assertInvalidSchema(svg);
        ObjectNode oversize = validPayload();
        ((ObjectNode) oversize.get("attachments").get(0)).put("sizeBytes", 5 * 1024 * 1024 + 1);
        assertInvalidSchema(oversize);
        ObjectNode badDigest = validPayload();
        ((ObjectNode) badDigest.get("attachments").get(0)).put("sha256", "XYZ");
        assertInvalidSchema(badDigest);
    }

    @Test
    void acceptsAttachmentOfExactlyFiveMegabytes() {
        ObjectNode payload = validPayload();
        ((ObjectNode) payload.get("attachments").get(0)).put("sizeBytes", 5 * 1024 * 1024);

        assertThat(FeedbackIngestPolicy.requireValidIngest(payload).attachments().get(0).sizeBytes()).isEqualTo(5 * 1024 * 1024);
    }

    @Test
    void rejectsScreenFieldsThatContradictAboutScreen() {
        ObjectNode aboutScreenWithoutPattern = validPayload();
        aboutScreenWithoutPattern.remove("screenPattern");
        assertInvalidSchema(aboutScreenWithoutPattern);
        ObjectNode notAboutScreenWithPattern = validPayload();
        notAboutScreenWithPattern.put("aboutScreen", false);
        assertInvalidSchema(notAboutScreenWithPattern);
    }

    @Test
    void trimsTextAndStripsControlCharactersAndTruncatesToTheMaximum() {
        ObjectNode payload = validPayload();
        payload.put("title", "  Titulo\u0007 con control  ");
        payload.put("detail", "d".repeat(4100));

        FeedbackIngest ingest = FeedbackIngestPolicy.requireValidIngest(payload);

        assertThat(ingest.title()).isEqualTo("Titulo con control");
        assertThat(ingest.detail()).hasSize(4000);
    }

    @Test
    void keepsLineBreaksInDetailButNotInTitle() {
        ObjectNode payload = validPayload();
        payload.put("title", "uno\ndos");
        payload.put("detail", "linea uno\nlinea dos");

        FeedbackIngest ingest = FeedbackIngestPolicy.requireValidIngest(payload);

        assertThat(ingest.title()).isEqualTo("unodos");
        assertThat(ingest.detail()).isEqualTo("linea uno\nlinea dos");
    }

    @Test
    void rejectsTitleThatIsBlankAfterNormalization() {
        ObjectNode payload = validPayload();
        payload.put("title", " \u0007 ");

        assertInvalidSchema(payload);
    }

    @Test
    void acceptsBlankReporterEmailBecauseSomePeopleHaveNone() {
        ObjectNode payload = validPayload();
        payload.put("reporterEmail", "");

        assertThat(FeedbackIngestPolicy.requireValidIngest(payload).reporterEmail()).isEmpty();
    }

    @Test
    void rejectsSubmittedAtThatIsNotAnInstant() {
        ObjectNode payload = validPayload();
        payload.put("submittedAt", "ayer");

        assertInvalidSchema(payload);
    }
}
