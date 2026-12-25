package com.red_escuela.backend.notification.broadcast.audience.specialist;

import com.red_escuela.backend.identity.api.MinorGuardianEmailCollisionFinder;
import com.red_escuela.backend.notification.broadcast.domain.BroadcastCategory;
import com.red_escuela.backend.notification.broadcast.domain.ChannelType;
import com.red_escuela.backend.notification.broadcast.domain.ConsentDecision;
import com.red_escuela.backend.notification.broadcast.domain.PhoneNumberNormalizer;
import com.red_escuela.backend.notification.broadcast.specialist.ContactConsentLedger;
import com.red_escuela.backend.notification.delivery.suppression.specialist.SuppressedEmailAddressKeeper;
import com.red_escuela.backend.notification.broadcast.audience.domain.AudienceRecipient;
import com.red_escuela.backend.notification.broadcast.audience.domain.ExclusionReason;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class RecipientEligibilityEvaluator {

    private final ContactConsentLedger consentLedger;

    private final MinorGuardianEmailCollisionFinder minorGuardianEmailCollisionFinder;

    private final SuppressedEmailAddressKeeper suppressedAddressKeeper;

    public RecipientEligibilityEvaluator(ContactConsentLedger consentLedger, MinorGuardianEmailCollisionFinder minorGuardianEmailCollisionFinder,
                                         SuppressedEmailAddressKeeper suppressedAddressKeeper) {
        this.suppressedAddressKeeper = suppressedAddressKeeper;
        this.consentLedger = consentLedger;
        this.minorGuardianEmailCollisionFinder = minorGuardianEmailCollisionFinder;
    }

    public Optional<ExclusionReason> findExclusionReason(AudienceRecipient recipient, ChannelType channel, BroadcastCategory category) {
        Optional<ExclusionReason> addressReason = findAddressExclusionReason(recipient, channel);
        if (addressReason.isPresent()) {
            return addressReason;
        }
        if (channel == ChannelType.EMAIL && !suppressedAddressKeeper.findSuppressedAmong(List.of(recipient.email())).isEmpty()) {
            return Optional.of(ExclusionReason.SUPPRESSED_HARD_BOUNCE);
        }
        if (channel == ChannelType.EMAIL && !minorGuardianEmailCollisionFinder.findMinorPersonIdsWithEmailSharedWithGuardian(List.of(recipient.personId())).isEmpty()) {
            return Optional.of(ExclusionReason.NO_CHANNEL_ADDRESS);
        }
        return consentExclusionReason(consentLedger.isAllowed(recipient.personId(), channel, category));
    }

    public Map<Long, ExclusionReason> findExclusionReasons(List<AudienceRecipient> recipients, ChannelType channel, BroadcastCategory category) {
        Map<Long, ExclusionReason> reasons = new HashMap<>();
        List<Long> withAddress = new ArrayList<>();
        for (AudienceRecipient recipient : recipients) {
            Optional<ExclusionReason> addressReason = findAddressExclusionReason(recipient, channel);
            if (addressReason.isPresent()) {
                reasons.put(recipient.personId(), addressReason.get());
            } else {
                withAddress.add(recipient.personId());
            }
        }
        List<Long> notSuppressed = withoutSuppressedAddresses(recipients, withAddress, channel, reasons);
        List<Long> eligibleForConsent = notSuppressed;
        if (channel == ChannelType.EMAIL) {
            Set<Long> minorsOnGuardianEmail = minorGuardianEmailCollisionFinder.findMinorPersonIdsWithEmailSharedWithGuardian(notSuppressed);
            minorsOnGuardianEmail.forEach(personId -> reasons.put(personId, ExclusionReason.NO_CHANNEL_ADDRESS));
            eligibleForConsent = notSuppressed.stream().filter(personId -> !minorsOnGuardianEmail.contains(personId)).toList();
        }
        consentLedger.isAllowedAll(eligibleForConsent, channel, category).forEach((personId, decision) ->
                consentExclusionReason(decision).ifPresent(reason -> reasons.put(personId, reason)));
        return reasons;
    }

    private List<Long> withoutSuppressedAddresses(List<AudienceRecipient> recipients, List<Long> withAddress, ChannelType channel,
                                                  Map<Long, ExclusionReason> reasons) {
        if (channel != ChannelType.EMAIL) {
            return withAddress;
        }
        Set<Long> suppressedPersonIds = findSuppressedPersonIds(recipients, Set.copyOf(withAddress));
        suppressedPersonIds.forEach(personId -> reasons.put(personId, ExclusionReason.SUPPRESSED_HARD_BOUNCE));
        return withAddress.stream().filter(personId -> !suppressedPersonIds.contains(personId)).toList();
    }

    private Set<Long> findSuppressedPersonIds(List<AudienceRecipient> recipients, Set<Long> withAddress) {
        List<AudienceRecipient> candidates = recipients.stream().filter(recipient -> withAddress.contains(recipient.personId())).toList();
        Set<String> suppressedEmails = suppressedAddressKeeper.findSuppressedAmong(candidates.stream().map(AudienceRecipient::email).toList());
        return candidates.stream()
                .filter(recipient -> suppressedEmails.contains(recipient.email().strip().toLowerCase(Locale.ROOT)))
                .map(AudienceRecipient::personId)
                .collect(Collectors.toSet());
    }

    private static Optional<ExclusionReason> findAddressExclusionReason(AudienceRecipient recipient, ChannelType channel) {
        if (channel == ChannelType.EMAIL) {
            if (recipient.email() == null || recipient.email().isBlank()) {
                return Optional.of(ExclusionReason.NO_CHANNEL_ADDRESS);
            }
            if (!recipient.emailVerified()) {
                return Optional.of(ExclusionReason.NO_VERIFIED_EMAIL);
            }
        } else {
            if (recipient.phoneNumber() == null || recipient.phoneNumber().isBlank()) {
                return Optional.of(ExclusionReason.NO_CHANNEL_ADDRESS);
            }
            if (PhoneNumberNormalizer.normalizeArgentineMobile(recipient.phoneNumber()).isEmpty()) {
                return Optional.of(ExclusionReason.NO_VALID_PHONE);
            }
        }
        return Optional.empty();
    }

    private static Optional<ExclusionReason> consentExclusionReason(ConsentDecision decision) {
        if (decision.allowed()) {
            return Optional.empty();
        }
        return Optional.of(switch (decision.denialReason()) {
            case OPTED_OUT -> ExclusionReason.OPTED_OUT;
            case NO_CONSENT -> ExclusionReason.NO_CONSENT;
        });
    }
}
