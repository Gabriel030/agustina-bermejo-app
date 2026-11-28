package com.red_escuela.backend.notification.delivery.infrastructure;

import com.red_escuela.backend.notification.delivery.specialist.WhatsAppProviderRejectedException;
import com.red_escuela.backend.notification.delivery.specialist.WhatsAppProviderUnavailableException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BrevoWhatsAppTranslatorTest {

    private final BrevoWhatsAppTranslator translator = new BrevoWhatsAppTranslator(
            new BrevoWhatsAppProperties("http://unused", "key", "+54 9 11 5555-0000", 1000, 1000));

    @Test
    void requestCarriesNumericTemplateIdSenderAndDigitsOnlyRecipient() {
        var request = translator.toSendMessageRequest("+5491112345678", " 465118589032810 ", List.of());

        assertThat(request).containsEntry("templateId", 465118589032810L)
                .containsEntry("senderNumber", "5491155550000")
                .containsEntry("contactNumbers", List.of("5491112345678"));
        assertThat(request).hasSize(3);
    }

    @Test
    void nonNumericTemplateIdIsRejectedForGood() {
        assertThatThrownBy(() -> translator.toSendMessageRequest("+5491112345678", "aviso_general", List.of()))
                .isInstanceOfSatisfying(WhatsAppProviderRejectedException.class, rejection -> {
                    assertThat(rejection.statusCode()).isEqualTo(400);
                    assertThat(rejection.errorCode()).isEqualTo("INVALID_TEMPLATE_ID");
                });
    }

    @Test
    void templateVariablesAreRejectedBecauseTheDocumentedContractHasNoField() {
        assertThatThrownBy(() -> translator.toSendMessageRequest("+5491112345678", "123", List.of("Ana")))
                .isInstanceOfSatisfying(WhatsAppProviderRejectedException.class,
                        rejection -> assertThat(rejection.errorCode()).isEqualTo("TEMPLATE_VARIABLES_NOT_SUPPORTED"));
    }

    @Test
    void createdResponseYieldsTheMessageIdAsReceipt() {
        var receipt = translator.toReceipt(new BrevoRawResponse(201, "{\"messageId\":\"23befbae-1505-47a8-bd27-e30ef739f32c\"}"));

        assertThat(receipt.providerMessageId()).isEqualTo("23befbae-1505-47a8-bd27-e30ef739f32c");
    }

    @Test
    void createdResponseWithoutMessageIdIsUnavailable() {
        assertThatThrownBy(() -> translator.toReceipt(new BrevoRawResponse(201, "{}")))
                .isInstanceOf(WhatsAppProviderUnavailableException.class);
        assertThatThrownBy(() -> translator.toReceipt(new BrevoRawResponse(201, null)))
                .isInstanceOf(WhatsAppProviderUnavailableException.class);
    }

    @Test
    void badRequestIsRejectedWithTheBrevoErrorCode() {
        assertThatThrownBy(() -> translator.toReceipt(new BrevoRawResponse(400, "{\"code\":\"invalid_parameter\",\"message\":\"x\"}")))
                .isInstanceOfSatisfying(WhatsAppProviderRejectedException.class, rejection -> {
                    assertThat(rejection.statusCode()).isEqualTo(400);
                    assertThat(rejection.errorCode()).isEqualTo("invalid_parameter");
                });
    }

    @Test
    void clientErrorWithUnreadableBodyFallsBackToTheHttpStatusCode() {
        assertThatThrownBy(() -> translator.toReceipt(new BrevoRawResponse(404, "<html>")))
                .isInstanceOfSatisfying(WhatsAppProviderRejectedException.class,
                        rejection -> assertThat(rejection.errorCode()).isEqualTo("HTTP_404"));
    }

    @Test
    void tooManyRequestsAndServerErrorsAreRetryable() {
        assertThatThrownBy(() -> translator.toReceipt(new BrevoRawResponse(429, "{\"code\":\"x\"}")))
                .isInstanceOf(WhatsAppProviderUnavailableException.class);
        assertThatThrownBy(() -> translator.toReceipt(new BrevoRawResponse(503, "")))
                .isInstanceOf(WhatsAppProviderUnavailableException.class);
    }

    @Test
    void unauthorizedIsUnavailableSoTheCircuitOpensWithAnExpiredKey() {
        assertThatThrownBy(() -> translator.toReceipt(new BrevoRawResponse(401, "{\"code\":\"unauthorized\"}")))
                .isInstanceOf(WhatsAppProviderUnavailableException.class);
    }

    @Test
    void forbiddenIsUnavailableSoTheCircuitOpensWithARevokedKey() {
        assertThatThrownBy(() -> translator.toReceipt(new BrevoRawResponse(403, "{\"code\":\"permission_denied\"}")))
                .isInstanceOf(WhatsAppProviderUnavailableException.class);
    }

    @Test
    void requestTimeoutIsUnavailableSoTheDeliveryIsRetried() {
        assertThatThrownBy(() -> translator.toReceipt(new BrevoRawResponse(408, "")))
                .isInstanceOf(WhatsAppProviderUnavailableException.class);
    }

    @Test
    void successBoundaryIsInclusiveOf200AndExclusiveOf300() {
        assertThat(translator.toReceipt(new BrevoRawResponse(200, "{\"messageId\":\"a\"}")).providerMessageId()).isEqualTo("a");
        assertThatThrownBy(() -> translator.toReceipt(new BrevoRawResponse(302, "{\"messageId\":\"a\"}")))
                .isInstanceOf(WhatsAppProviderUnavailableException.class);
    }
}
