package com.red_escuela.backend.billing.recipient.service;

import com.red_escuela.backend.billing.recipient.domain.BillingRecipientProfile;
import com.red_escuela.backend.billing.recipient.domain.BillingRecipientValues;
import com.red_escuela.backend.billing.recipient.dto.BillingRecipientResponse;
import com.red_escuela.backend.billing.recipient.repository.BillingRecipientProfileRepository;
import com.red_escuela.backend.identity.api.PersonBillingIdentity;
import com.red_escuela.backend.identity.api.PersonBillingIdentityFinder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class BillingRecipientReader {

    private final PersonBillingIdentityFinder identityFinder;
    private final BillingRecipientProfileRepository profileRepository;

    public BillingRecipientReader(PersonBillingIdentityFinder identityFinder, BillingRecipientProfileRepository profileRepository) {
        this.identityFinder = identityFinder;
        this.profileRepository = profileRepository;
    }

    @Transactional(readOnly = true)
    public BillingRecipientResponse readForStudent(Long studentId) {
        PersonBillingIdentity identity = identityFinder.findByStudentId(studentId);
        BillingRecipientValues values = profileRepository.findByPersonId(identity.personId())
                .map(BillingRecipientProfile::values)
                .orElseGet(BillingRecipientValues::self);
        return BillingRecipientResponse.presenting(values, identity);
    }
}
