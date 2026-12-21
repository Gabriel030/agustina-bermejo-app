package com.red_escuela.backend.identity.service;

import com.red_escuela.backend.identity.dto.PersonPasskeyListResponse;
import com.red_escuela.backend.identity.entity.PersonPasskey;
import com.red_escuela.backend.identity.repository.PersonPasskeyRepository;
import com.red_escuela.backend.identity.specialist.PasskeyItemAssembler;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
public class PersonPasskeysAdminReader {
    private final PersonPasskeyRepository personPasskeyRepository;
    private final PasskeyItemAssembler passkeyItemAssembler;

    public PersonPasskeysAdminReader(PersonPasskeyRepository personPasskeyRepository, PasskeyItemAssembler passkeyItemAssembler) {
        this.personPasskeyRepository = personPasskeyRepository;
        this.passkeyItemAssembler = passkeyItemAssembler;
    }

    @Transactional(readOnly = true)
    public PersonPasskeyListResponse read(Long personId) {
        List<PersonPasskey> passkeys = personPasskeyRepository.findByPersonIdAndRevokedAtIsNull(personId);
        return new PersonPasskeyListResponse(passkeys.stream()
                .sorted(Comparator.comparing(PersonPasskey::getCreatedAt).thenComparing(PersonPasskey::getId))
                .map(passkeyItemAssembler::assemble)
                .toList());
    }
}
