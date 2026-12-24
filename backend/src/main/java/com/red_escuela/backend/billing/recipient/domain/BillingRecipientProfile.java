package com.red_escuela.backend.billing.recipient.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "billing_recipient_profile")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BillingRecipientProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "person_id", nullable = false, updatable = false)
    private Long personId;

    @Enumerated(EnumType.STRING)
    @Column(name = "mode", nullable = false, length = 20)
    private BillingRecipientMode mode;

    @Column(name = "legal_name", length = 200)
    private String legalName;

    @Enumerated(EnumType.STRING)
    @Column(name = "document_type", length = 10)
    private BillingDocumentType documentType;

    @Column(name = "document_number", length = 20)
    private String documentNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "vat_condition", length = 30)
    private VatCondition vatCondition;

    @Column(name = "fiscal_address", length = 300)
    private String fiscalAddress;

    @Column(name = "email", length = 254)
    private String email;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public static BillingRecipientProfile create(Long personId, BillingRecipientValues values, LocalDateTime now) {
        BillingRecipientProfile profile = new BillingRecipientProfile();
        profile.personId = personId;
        profile.createdAt = now;
        profile.replaceWith(values, now);
        return profile;
    }

    public BillingRecipientValues values() {
        return new BillingRecipientValues(mode, legalName, documentType, documentNumber, vatCondition, fiscalAddress, email);
    }

    public void replaceWith(BillingRecipientValues values, LocalDateTime now) {
        this.mode = values.mode();
        this.legalName = values.legalName();
        this.documentType = values.documentType();
        this.documentNumber = values.documentNumber();
        this.vatCondition = values.vatCondition();
        this.fiscalAddress = values.fiscalAddress();
        this.email = values.email();
        this.updatedAt = now;
    }
}
