package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.api.SubjectNotFoundException;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.config.TestSubjectCodes;
import com.red_escuela.backend.evaluation.domain.GradeRoundingSource;
import com.red_escuela.backend.evaluation.dto.ChangeGradeRoundingRequest;
import com.red_escuela.backend.evaluation.dto.GradeRoundingOverviewResponse;
import com.red_escuela.backend.evaluation.dto.GradeRoundingSettingResponse;
import com.red_escuela.backend.evaluation.exception.GradeRoundingYearInThePastException;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.GradeRounding;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.time.ApplicationTime;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class GradeRoundingSettingEditorIT extends AbstractIntegrationTest {

    private static final AtomicInteger DNI_SEQUENCE = new AtomicInteger(84000000);
    private static final int CURRENT_YEAR = 2026;

    @Autowired
    private GradeRoundingSettingEditor editor;
    @Autowired
    private EntityManager entityManager;

    @BeforeEach
    void fixTheClockInDecember2026AndActAsDirector() {
        ApplicationTime.useClock(Clock.fixed(Instant.parse("2026-12-25T12:00:00Z"), ZoneId.of("UTC")));
        Person director = persistPerson();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(director.getId().toString(), "n/a", List.of()));
    }

    @AfterEach
    void restoreTheClockAndClearTheSecurityContext() {
        ApplicationTime.useClock(Clock.systemDefaultZone());
        SecurityContextHolder.clearContext();
    }

    private Person persistPerson() {
        String dni = String.valueOf(DNI_SEQUENCE.incrementAndGet());
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setName("Director");
        person.setLastname(dni);
        person.setDni(dni);
        person.setUsername(dni);
        person.setEmail(dni + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        entityManager.persist(person);
        return person;
    }

    private Subject persistSubject() {
        Subject subject = new Subject();
        subject.setCode(TestSubjectCodes.next());
        subject.setName("Materia de redondeo");
        entityManager.persist(subject);
        return subject;
    }

    private ChangeGradeRoundingRequest request(GradeRounding courseworkMode, GradeRounding finalMode, int finalDecimals) {
        return new ChangeGradeRoundingRequest(courseworkMode, finalMode, finalDecimals);
    }

    @Test
    void givenNoSettings_whenReadingTheInstitute_thenTheDefaultReproducesTheCurrentBehavior() {
        GradeRoundingOverviewResponse overview = editor.readInstitute(CURRENT_YEAR);

        assertThat(overview.settings()).isEmpty();
        assertThat(overview.inForce().source()).isEqualTo(GradeRoundingSource.DEFAULT);
        assertThat(overview.inForce().courseworkMode()).isEqualTo(GradeRounding.NONE);
        assertThat(overview.inForce().finalMode()).isEqualTo(GradeRounding.NONE);
        assertThat(overview.inForce().finalDecimals()).isEqualTo(2);
    }

    @Test
    void givenAnInstituteSettingForNextCycle_whenReadingEachCycle_thenOnlyTheLaterOneSeesIt() {
        editor.changeInstitute(2027, request(GradeRounding.NEAREST_INTEGER, GradeRounding.NONE, 1));

        GradeRoundingOverviewResponse current = editor.readInstitute(2026);
        GradeRoundingOverviewResponse next = editor.readInstitute(2027);
        GradeRoundingOverviewResponse afterNext = editor.readInstitute(2028);

        assertThat(current.inForce().source()).isEqualTo(GradeRoundingSource.DEFAULT);
        assertThat(next.inForce().source()).isEqualTo(GradeRoundingSource.INSTITUTE);
        assertThat(next.inForce().courseworkMode()).isEqualTo(GradeRounding.NEAREST_INTEGER);
        assertThat(next.inForce().finalDecimals()).isEqualTo(1);
        assertThat(afterNext.inForce().effectiveFromYear()).isEqualTo(2027);
        assertThat(afterNext.settings()).extracting(GradeRoundingSettingResponse::effectiveFromYear).containsExactly(2027);
    }

    @Test
    void givenTheSameCycleChangedTwice_whenReading_thenThereIsOneSettingWithTheLastValue() {
        editor.changeInstitute(2027, request(GradeRounding.HALF_POINT, GradeRounding.NONE, 2));
        editor.changeInstitute(2027, request(GradeRounding.UP_TO_INTEGER, GradeRounding.HALF_POINT, 0));

        GradeRoundingOverviewResponse overview = editor.readInstitute(2027);

        assertThat(overview.settings()).hasSize(1);
        assertThat(overview.inForce().courseworkMode()).isEqualTo(GradeRounding.UP_TO_INTEGER);
        assertThat(overview.inForce().finalMode()).isEqualTo(GradeRounding.HALF_POINT);
    }

    @Test
    void givenASubjectSettingAndAnInstituteSetting_whenReadingTheSubject_thenTheSubjectOneWins() {
        Subject subject = persistSubject();
        editor.changeInstitute(2027, request(GradeRounding.NEAREST_INTEGER, GradeRounding.NONE, 2));
        editor.changeSubject(subject.getId(), 2027, request(GradeRounding.NONE, GradeRounding.UP_TO_INTEGER, 0));

        GradeRoundingOverviewResponse ofSubject = editor.readSubject(subject.getId(), 2027);
        GradeRoundingOverviewResponse ofInstitute = editor.readInstitute(2027);

        assertThat(ofSubject.inForce().source()).isEqualTo(GradeRoundingSource.SUBJECT);
        assertThat(ofSubject.inForce().finalMode()).isEqualTo(GradeRounding.UP_TO_INTEGER);
        assertThat(ofInstitute.inForce().courseworkMode()).isEqualTo(GradeRounding.NEAREST_INTEGER);
    }

    @Test
    void givenASubjectWithoutOwnSettings_whenReading_thenItInheritsTheInstituteOne() {
        Subject subject = persistSubject();
        editor.changeInstitute(2027, request(GradeRounding.HALF_POINT, GradeRounding.NONE, 2));

        GradeRoundingOverviewResponse overview = editor.readSubject(subject.getId(), 2027);

        assertThat(overview.settings()).isEmpty();
        assertThat(overview.inForce().source()).isEqualTo(GradeRoundingSource.INSTITUTE);
        assertThat(overview.inForce().courseworkMode()).isEqualTo(GradeRounding.HALF_POINT);
    }

    @Test
    void givenACycleThatAlreadyPassed_whenChangingTheRounding_thenItIsRejected() {
        assertThatThrownBy(() -> editor.changeInstitute(2025, request(GradeRounding.NONE, GradeRounding.NONE, 2)))
                .isInstanceOf(GradeRoundingYearInThePastException.class);
    }

    @Test
    void givenTheCurrentCycle_whenChangingTheRounding_thenItIsAccepted() {
        GradeRoundingSettingResponse response = editor.changeInstitute(CURRENT_YEAR, request(GradeRounding.NONE, GradeRounding.NONE, 2));

        assertThat(response.effectiveFromYear()).isEqualTo(CURRENT_YEAR);
    }

    @Test
    void givenAnUnknownSubject_whenChangingTheRounding_thenItIsRejected() {
        assertThatThrownBy(() -> editor.changeSubject(-1L, 2027, request(GradeRounding.NONE, GradeRounding.NONE, 2)))
                .isInstanceOf(SubjectNotFoundException.class);
    }
}
