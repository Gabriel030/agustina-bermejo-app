package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.dto.SubjectResponse;
import com.red_escuela.backend.academicstructure.dto.UpdateSubjectRequest;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectStatus;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.config.TestSubjectCodes;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class SubjectOptionsIT extends AbstractIntegrationTest {

    @Autowired
    private SubjectService subjectService;
    @Autowired
    private EntityManager entityManager;

    @Test
    void givenNewSubject_whenRead_thenOptionsKeepTheCurrentBehavior() {
        Subject subject = persistSubject();

        SubjectResponse response = SubjectResponse.from(subjectService.get(subject.getId()));

        assertThat(response.excludedFromGraduation()).isFalse();
        assertThat(response.excludedFromAverage()).isFalse();
        assertThat(response.freeExamAllowed()).isFalse();
    }

    @Test
    void givenOptionsRequested_whenUpdate_thenTheyAreStored() {
        Subject subject = persistSubject();

        subjectService.update(subject.getId(), updateWith(true, true, true));
        entityManager.flush();
        entityManager.clear();

        SubjectResponse response = SubjectResponse.from(subjectService.get(subject.getId()));
        assertThat(response.excludedFromGraduation()).isTrue();
        assertThat(response.excludedFromAverage()).isTrue();
        assertThat(response.freeExamAllowed()).isTrue();
    }

    @Test
    void givenOptionsOmitted_whenUpdate_thenTheyKeepTheirValue() {
        Subject subject = persistSubject();
        subjectService.update(subject.getId(), updateWith(true, false, true));

        subjectService.update(subject.getId(), updateWith(null, null, null));

        SubjectResponse response = SubjectResponse.from(subjectService.get(subject.getId()));
        assertThat(response.excludedFromGraduation()).isTrue();
        assertThat(response.excludedFromAverage()).isFalse();
        assertThat(response.freeExamAllowed()).isTrue();
    }

    @Test
    void givenOneOptionChanged_whenUpdate_thenTheOthersAreUntouched() {
        Subject subject = persistSubject();
        subjectService.update(subject.getId(), updateWith(true, true, true));

        subjectService.update(subject.getId(), updateWith(false, null, null));

        SubjectResponse response = SubjectResponse.from(subjectService.get(subject.getId()));
        assertThat(response.excludedFromGraduation()).isFalse();
        assertThat(response.excludedFromAverage()).isTrue();
        assertThat(response.freeExamAllowed()).isTrue();
    }

    private UpdateSubjectRequest updateWith(Boolean excludedFromGraduation, Boolean excludedFromAverage, Boolean freeExamAllowed) {
        return new UpdateSubjectRequest(null, null, null, null, null, null, null, null, null, null, null, null, null,
                excludedFromGraduation, excludedFromAverage, freeExamAllowed);
    }

    private Subject persistSubject() {
        Subject subject = new Subject();
        subject.setStatus(SubjectStatus.ACTIVE);
        subject.setCode(TestSubjectCodes.next());
        subject.setName("Materia " + subject.getCode());
        entityManager.persist(subject);
        entityManager.flush();
        return subject;
    }
}
