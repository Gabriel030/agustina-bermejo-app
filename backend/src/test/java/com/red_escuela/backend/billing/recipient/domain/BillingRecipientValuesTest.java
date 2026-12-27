package com.red_escuela.backend.billing.recipient.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.red_escuela.backend.billing.recipient.exception.BillingRecipientCuitRequiredException;
import com.red_escuela.backend.billing.recipient.exception.BillingRecipientDniRequiresFinalConsumerException;
import com.red_escuela.backend.billing.recipient.exception.InvalidBillingDocumentNumberException;
import com.red_escuela.backend.billing.recipient.exception.InvalidCuitException;
import com.red_escuela.backend.shared.exception.RequestFieldRequiredException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class BillingRecipientValuesTest {

    private static BillingRecipientValues thirdParty(BillingDocumentType type, String number, VatCondition vat) {
        return BillingRecipientValues.thirdParty("Pérez SRL", type, number, vat, null, null);
    }

    @ParameterizedTest
    @EnumSource(value = VatCondition.class, names = {"RESPONSABLE_INSCRIPTO", "MONOTRIBUTISTA"})
    void givenConditionThatRequiresCuit_whenDocumentIsNotCuit_thenIsRejected(VatCondition vat) {
        assertThatThrownBy(() -> thirdParty(BillingDocumentType.CUIL, "20123456786", vat)).isInstanceOf(BillingRecipientCuitRequiredException.class);
        assertThatThrownBy(() -> thirdParty(BillingDocumentType.DNI, "30111222", vat)).isInstanceOf(BillingRecipientCuitRequiredException.class);
    }

    @ParameterizedTest
    @EnumSource(value = VatCondition.class, names = {"RESPONSABLE_INSCRIPTO", "MONOTRIBUTISTA"})
    void givenConditionThatRequiresCuit_whenDocumentIsValidCuit_thenIsAccepted(VatCondition vat) {
        BillingRecipientValues values = thirdParty(BillingDocumentType.CUIT, "20-12345678-6", vat);

        assertThat(values.documentNumber()).isEqualTo("20123456786");
    }

    @ParameterizedTest
    @EnumSource(value = VatCondition.class, names = {"EXENTO", "NO_ALCANZADO"})
    void givenConditionThatDoesNotAcceptDni_whenDocumentIsDni_thenIsRejected(VatCondition vat) {
        assertThatThrownBy(() -> thirdParty(BillingDocumentType.DNI, "30111222", vat))
                .isInstanceOf(BillingRecipientDniRequiresFinalConsumerException.class);
    }

    @Test
    void givenFinalConsumer_whenDocumentIsDni_thenIsAccepted() {
        assertThat(thirdParty(BillingDocumentType.DNI, "30111222", VatCondition.CONSUMIDOR_FINAL).documentType()).isEqualTo(BillingDocumentType.DNI);
    }

    @Test
    void givenFinalConsumer_whenDocumentIsCuil_thenIsAccepted() {
        assertThat(thirdParty(BillingDocumentType.CUIL, "27-12345678-0", VatCondition.CONSUMIDOR_FINAL).documentNumber()).isEqualTo("27123456780");
    }

    @Test
    void givenExempt_whenDocumentIsCuitWithWrongVerifier_thenIsRejected() {
        assertThatThrownBy(() -> thirdParty(BillingDocumentType.CUIT, "20-12345678-5", VatCondition.EXENTO)).isInstanceOf(InvalidCuitException.class);
    }

    @Test
    void givenFinalConsumer_whenDniHasSixDigits_thenIsRejected() {
        assertThatThrownBy(() -> thirdParty(BillingDocumentType.DNI, "123456", VatCondition.CONSUMIDOR_FINAL))
                .isInstanceOf(InvalidBillingDocumentNumberException.class);
    }

    @Test
    void givenMissingRequiredFields_whenCreatingThirdParty_thenIsRejected() {
        assertThatThrownBy(() -> BillingRecipientValues.thirdParty(" ", BillingDocumentType.CUIT, "20123456786", VatCondition.EXENTO, null, null))
                .isInstanceOf(RequestFieldRequiredException.class);
        assertThatThrownBy(() -> BillingRecipientValues.thirdParty("Pérez", null, "20123456786", VatCondition.EXENTO, null, null))
                .isInstanceOf(RequestFieldRequiredException.class);
        assertThatThrownBy(() -> BillingRecipientValues.thirdParty("Pérez", BillingDocumentType.CUIT, null, VatCondition.EXENTO, null, null))
                .isInstanceOf(RequestFieldRequiredException.class);
        assertThatThrownBy(() -> BillingRecipientValues.thirdParty("Pérez", BillingDocumentType.CUIT, "20123456786", null, null, null))
                .isInstanceOf(RequestFieldRequiredException.class);
    }

    @Test
    void givenBlankOptionalFields_whenCreatingThirdParty_thenTheyBecomeNull() {
        BillingRecipientValues values = BillingRecipientValues.thirdParty("  Pérez SRL ", BillingDocumentType.CUIT, "20123456786",
                VatCondition.EXENTO, "  ", "");

        assertThat(values.legalName()).isEqualTo("Pérez SRL");
        assertThat(values.fiscalAddress()).isNull();
        assertThat(values.email()).isNull();
    }

    @Test
    void givenValues_whenBuildingAuditText_thenDocumentNumberIsMasked() {
        BillingRecipientValues values = thirdParty(BillingDocumentType.CUIT, "20-12345678-6", VatCondition.EXENTO);

        assertThat(values.toAuditText()).isEqualTo("THIRD_PARTY CUIT ********786 EXENTO");
    }

    @Test
    void givenSelf_whenBuildingAuditText_thenOnlyTheModeIsPresent() {
        assertThat(BillingRecipientValues.self().toAuditText()).isEqualTo("SELF");
    }
}
