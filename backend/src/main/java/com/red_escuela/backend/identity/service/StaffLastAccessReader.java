package com.red_escuela.backend.identity.service;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.repository.RefreshTokenRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class StaffLastAccessReader {

    private final RefreshTokenRepository refreshTokenRepository;

    public StaffLastAccessReader(RefreshTokenRepository refreshTokenRepository) {
        this.refreshTokenRepository = refreshTokenRepository;
    }

    @Transactional(readOnly = true)
    public Map<Person, LocalDateTime> lastAccessByPerson(Collection<Person> people) {
        Map<Person, LocalDateTime> lastAccessByPerson = new IdentityHashMap<>();
        if (people.isEmpty()) {
            return lastAccessByPerson;
        }
        Map<Long, Person> personById = people.stream().collect(Collectors.toMap(Person::getId, Function.identity()));
        refreshTokenRepository.findLastSessionByPersonIdIn(personById.keySet())
                .forEach(lastSession -> lastAccessByPerson.put(personById.get(lastSession.getPersonId()), lastSession.getLastSessionAt()));
        return lastAccessByPerson;
    }
}
