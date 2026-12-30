package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.evaluation.dto.ExamBoardGradeChangeResponse;
import com.red_escuela.backend.evaluation.entity.ExamBoardGradeChange;
import com.red_escuela.backend.evaluation.entity.ExamBoardRegistration;
import com.red_escuela.backend.evaluation.exception.ExamBoardGradeChangeNotFoundException;
import com.red_escuela.backend.evaluation.exception.ExamBoardNotFoundException;
import com.red_escuela.backend.evaluation.repository.ExamBoardGradeChangeRepository;
import com.red_escuela.backend.evaluation.repository.ExamBoardRegistrationRepository;
import com.red_escuela.backend.evaluation.repository.ExamBoardRepository;
import com.red_escuela.backend.identity.api.PersonNameFinder;
import com.red_escuela.backend.identity.entity.Person;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class ExamBoardGradeChangeReader {

    private final ExamBoardRepository examBoardRepository;
    private final ExamBoardRegistrationRepository registrationRepository;
    private final ExamBoardGradeChangeRepository changeRepository;
    private final PersonNameFinder personNameFinder;

    public ExamBoardGradeChangeReader(ExamBoardRepository examBoardRepository,
                                      ExamBoardRegistrationRepository registrationRepository,
                                      ExamBoardGradeChangeRepository changeRepository,
                                      PersonNameFinder personNameFinder) {
        this.examBoardRepository = examBoardRepository;
        this.registrationRepository = registrationRepository;
        this.changeRepository = changeRepository;
        this.personNameFinder = personNameFinder;
    }

    @Transactional(readOnly = true)
    public List<ExamBoardGradeChangeResponse> read(Long examBoardId) {
        if (!examBoardRepository.existsById(examBoardId)) {
            throw new ExamBoardNotFoundException(examBoardId);
        }
        List<ExamBoardGradeChange> changes = changeRepository.findByExamBoardIdOrderByChangedAtAscIdAsc(examBoardId);
        Map<Long, String> studentNames = studentNamesOf(examBoardId);
        Map<Long, String> personNames = personNamesOf(changes);
        return changes.stream()
                .map(change -> ExamBoardGradeChangeResponse.of(change, studentNames.get(change.getRegistrationId()),
                        nameOf(personNames, change.getActorPersonId()), nameOf(personNames, change.getResolvedByPersonId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public ExamBoardGradeChangeResponse readOne(Long examBoardId, Long changeId) {
        return read(examBoardId).stream()
                .filter(response -> response.id().equals(changeId))
                .findFirst()
                .orElseThrow(() -> new ExamBoardGradeChangeNotFoundException(changeId));
    }

    private String nameOf(Map<Long, String> names, Long personId) {
        return personId == null ? null : names.get(personId);
    }

    private Map<Long, String> studentNamesOf(Long examBoardId) {
        return registrationRepository.findByExamBoardId(examBoardId).stream()
                .collect(Collectors.toMap(ExamBoardRegistration::getId, this::studentNameOf, (first, second) -> first));
    }

    private String studentNameOf(ExamBoardRegistration registration) {
        Person person = registration.getProgramSubjectSectionEnrollment() != null
                ? registration.getProgramSubjectSectionEnrollment().getStudent().getPerson()
                : registration.getCourseSubjectSectionEnrollment().getStudent().getPerson();
        return person.getName() + " " + person.getLastname();
    }

    private Map<Long, String> personNamesOf(List<ExamBoardGradeChange> changes) {
        List<Long> personIds = changes.stream()
                .flatMap(change -> Stream.of(change.getActorPersonId(), change.getResolvedByPersonId()))
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        return personNameFinder.findFullNamesByPersonId(personIds);
    }
}
