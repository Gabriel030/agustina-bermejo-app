package com.red_escuela.backend.billing.recipient.service;

import com.red_escuela.backend.billing.recipient.domain.BillingRecipientChange;
import com.red_escuela.backend.billing.recipient.dto.BillingRecipientChangeResponse;
import com.red_escuela.backend.billing.recipient.repository.BillingRecipientChangeRepository;
import com.red_escuela.backend.billing.recipient.repository.BillingRecipientProfileRepository;
import com.red_escuela.backend.identity.api.PersonBillingIdentityFinder;
import com.red_escuela.backend.identity.api.PersonNameFinder;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class BillingRecipientChangeReader {

    private final PersonBillingIdentityFinder identityFinder;
    private final BillingRecipientProfileRepository profileRepository;
    private final BillingRecipientChangeRepository changeRepository;
    private final PersonNameFinder nameFinder;

    public BillingRecipientChangeReader(PersonBillingIdentityFinder identityFinder, BillingRecipientProfileRepository profileRepository,
            BillingRecipientChangeRepository changeRepository, PersonNameFinder nameFinder) {
        this.identityFinder = identityFinder;
        this.profileRepository = profileRepository;
        this.changeRepository = changeRepository;
        this.nameFinder = nameFinder;
    }

    @Transactional(readOnly = true)
    public List<BillingRecipientChangeResponse> readForStudent(Long studentId) {
        Long personId = identityFinder.findByStudentId(studentId).personId();
        List<BillingRecipientChange> changes = profileRepository.findByPersonId(personId)
                .map(profile -> changeRepository.findByProfileIdOrderByChangedAtDescIdDesc(profile.getId()))
                .orElseGet(List::of);
        Set<Long> authorIds = changes.stream().map(BillingRecipientChange::getChangedByPersonId).collect(Collectors.toSet());
        Map<Long, String> authorNames = nameFinder.findFullNamesByPersonId(authorIds);
        return changes.stream().map(change -> BillingRecipientChangeResponse.from(change, authorNames.get(change.getChangedByPersonId()))).toList();
    }
}
