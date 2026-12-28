package com.red_escuela.backend.feedback.specialist;

import com.red_escuela.backend.feedback.domain.FeedbackSubmitter;
import com.red_escuela.backend.identity.api.PersonRoleNamesFinder;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.specialist.CurrentPersonService;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;

@Component
public class FeedbackSubmitterResolver {

    private final CurrentPersonService currentPersonService;
    private final PersonRoleNamesFinder personRoleNamesFinder;

    public FeedbackSubmitterResolver(CurrentPersonService currentPersonService, PersonRoleNamesFinder personRoleNamesFinder) {
        this.currentPersonService = currentPersonService;
        this.personRoleNamesFinder = personRoleNamesFinder;
    }

    public FeedbackSubmitter resolveCurrentSubmitter() {
        Person currentPerson = currentPersonService.resolveCurrentPerson();
        Long personId = currentPerson.getId();
        List<String> roleNames = personRoleNamesFinder.findRoleNamesByPersonId(List.of(personId)).getOrDefault(personId, List.of());
        String reporterName = currentPerson.getName() + " " + currentPerson.getLastname();
        String reporterEmail = currentPerson.getEmail() == null ? "" : currentPerson.getEmail().value();
        return new FeedbackSubmitter(personId, new HashSet<>(roleNames), reporterName, reporterEmail);
    }
}
