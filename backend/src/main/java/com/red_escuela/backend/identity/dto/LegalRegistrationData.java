package com.red_escuela.backend.identity.dto;

import com.red_escuela.backend.identity.api.AccountCreationConsentChoice;

import java.time.LocalDate;
import java.util.List;

public interface LegalRegistrationData {
    Boolean acceptedTerms();

    Boolean acceptedPrivacy();

    Boolean acceptedInstitutionalNotices();

    LocalDate birthDate();

    String guardianName();

    String guardianEmail();

    String guardianRelationship();

    default Boolean acceptedNewsletter() {
        return null;
    }

    default List<AccountCreationConsentChoice> contactConsents() {
        return null;
    }
}
