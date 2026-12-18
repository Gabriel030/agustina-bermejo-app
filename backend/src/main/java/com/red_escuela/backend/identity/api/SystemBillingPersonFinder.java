package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.shared.domain.DocumentType;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class SystemBillingPersonFinder {
    private static final String SYSTEM_BILLING_DOCUMENT_NUMBER = "SYSTEM-BILLING";

    private final PersonRepository personRepository;

    public SystemBillingPersonFinder(PersonRepository personRepository) {
        this.personRepository = personRepository;
    }

    @Transactional(readOnly = true)
    public Long systemBillingPersonId() {
        return personRepository.findByDocumentTypeAndDni(DocumentType.OTHER, SYSTEM_BILLING_DOCUMENT_NUMBER).map(Person::getId)
                .orElseThrow(() -> new IllegalStateException("The system billing person is missing: run the V576 migration"));
    }
}
