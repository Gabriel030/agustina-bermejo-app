package com.red_escuela.backend.billing.recipient.domain;

import com.red_escuela.backend.billing.recipient.exception.BillingRecipientCuitRequiredException;
import com.red_escuela.backend.billing.recipient.exception.BillingRecipientDniRequiresFinalConsumerException;
import com.red_escuela.backend.billing.recipient.exception.InvalidBillingDocumentNumberException;
import com.red_escuela.backend.shared.domain.DocumentType;
import com.red_escuela.backend.shared.exception.RequestFieldRequiredException;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public record BillingRecipientValues(BillingRecipientMode mode, String legalName, BillingDocumentType documentType, String documentNumber,
        VatCondition vatCondition, String fiscalAddress, String email) {

    private static final int VISIBLE_DIGITS = 3;

    public static BillingRecipientValues self() {
        return new BillingRecipientValues(BillingRecipientMode.SELF, null, null, null, null, null, null);
    }

    public static BillingRecipientValues thirdParty(String legalName, BillingDocumentType documentType, String documentNumber,
            VatCondition vatCondition, String fiscalAddress, String email) {
        String requiredLegalName = requiredText(legalName, "legalName");
        BillingDocumentType requiredDocumentType = required(documentType, "documentType");
        String requiredDocumentNumber = requiredText(documentNumber, "documentNumber");
        VatCondition requiredVatCondition = required(vatCondition, "vatCondition");
        if (requiredVatCondition.requiresCuit() && requiredDocumentType != BillingDocumentType.CUIT) {
            throw new BillingRecipientCuitRequiredException();
        }
        if (requiredDocumentType == BillingDocumentType.DNI && !requiredVatCondition.acceptsDni()) {
            throw new BillingRecipientDniRequiresFinalConsumerException();
        }
        String normalizedNumber = normalizedNumber(requiredDocumentType, requiredDocumentNumber);
        return new BillingRecipientValues(BillingRecipientMode.THIRD_PARTY, requiredLegalName, requiredDocumentType, normalizedNumber,
                requiredVatCondition, optionalText(fiscalAddress), optionalText(email));
    }

    public String maskedDocumentNumber() {
        if (documentNumber == null) {
            return null;
        }
        int hidden = Math.max(documentNumber.length() - VISIBLE_DIGITS, 0);
        return "*".repeat(hidden) + documentNumber.substring(hidden);
    }

    public String toAuditText() {
        return Stream.of(mode, documentType, maskedDocumentNumber(), vatCondition)
                .filter(Objects::nonNull)
                .map(Object::toString)
                .collect(Collectors.joining(" "));
    }

    private static String normalizedNumber(BillingDocumentType documentType, String documentNumber) {
        if (documentType.isTaxIdentifier()) {
            return Cuit.parse(documentNumber).value();
        }
        if (!DocumentType.DNI.accepts(documentNumber)) {
            throw new InvalidBillingDocumentNumberException();
        }
        return documentNumber;
    }

    private static <T> T required(T value, String field) {
        if (value == null) {
            throw new RequestFieldRequiredException("Falta el campo " + field);
        }
        return value;
    }

    private static String requiredText(String value, String field) {
        return required(optionalText(value), field);
    }

    private static String optionalText(String value) {
        return Optional.ofNullable(value).map(String::trim).filter(text -> !text.isEmpty()).orElse(null);
    }
}
