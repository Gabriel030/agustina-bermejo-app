package com.red_escuela.backend.billing.api;

import com.red_escuela.backend.billing.collections.service.OverdueContactSegment;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@Transactional(readOnly = true)
public class OverdueContactRoster {

    private final OverdueContactSegment segment;

    public OverdueContactRoster(OverdueContactSegment segment) {
        this.segment = segment;
    }

    public List<OverdueContactEntry> overdueContacts() {
        return segment.findContacts(ApplicationTime.today(), null, PageRequest.of(0, Integer.MAX_VALUE)).getContent().stream()
                .map(contact -> new OverdueContactEntry(contact.studentId(), contact.oldestDaysOverdue(), contact.overdueInstallments()))
                .toList();
    }
}
