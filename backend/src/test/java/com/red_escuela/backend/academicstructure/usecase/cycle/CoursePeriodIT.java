package com.red_escuela.backend.academicstructure.usecase.cycle;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.dto.CreateAcademicOfferingCycleRequest;
import com.red_escuela.backend.academicstructure.dto.UpdateCoursePeriodRequest;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.entity.TeachingMode;
import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.exception.CourseEditionDatesNotAllowedException;
import com.red_escuela.backend.academicstructure.exception.CycleNotEditableException;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class CoursePeriodIT extends AbstractIntegrationTest {

    private static final int YEAR = 2041;

    @Autowired
    private CreateAcademicOfferingCycleUseCase createCycle;

    @Autowired
    private ChangeCoursePeriodUseCase changeCoursePeriod;

    @Autowired
    private GetAcademicOfferingCycleUseCase getCycle;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private long[] courseAndTerm() {
        long[] ids = new long[3];
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            var fixtures = new CycleTestFixtures(entityManager);
            var term = fixtures.term(YEAR);
            com.red_escuela.backend.testsupport.HolidayFixtures.ensureHolidaysLoaded(entityManager, YEAR, YEAR + 1);
            var course = Course.builder().name("Curso de prueba").durationMonths(5).term(term)
                    .isActive(StatusType.ACTIVE).build();
            entityManager.persist(course);
            ids[0] = course.getId();
            ids[1] = term.getId();
            ids[2] = fixtures.person().getId();
        });
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(String.valueOf(ids[2]), null));
        return ids;
    }

    @Test
    void courseEditionStartingInOctoberKeepsItsOwnDatesAcrossTheYearEnd() {
        var ids = courseAndTerm();

        var created = createCycle.create(new CreateAcademicOfferingCycleRequest(
                null, ids[0], ids[1], LocalDate.of(YEAR, 10, 15), null, null, null));
        var stored = getCycle.get(created.id());

        assertThat(stored.startDate()).isEqualTo(LocalDate.of(YEAR, 10, 15));
        assertThat(stored.endDate()).isEqualTo(LocalDate.of(YEAR + 1, 3, 14));
        assertThat(stored.registrationEnd()).isEqualTo(LocalDateTime.of(YEAR, 11, 12, 23, 59, 59));
    }

    @Test
    void datesOfADraftCourseEditionCanBeChanged() {
        var ids = courseAndTerm();
        var created = createCycle.create(new CreateAcademicOfferingCycleRequest(null, ids[0], ids[1]));

        changeCoursePeriod.changeCoursePeriod(created.id(),
                new UpdateCoursePeriodRequest(LocalDate.of(YEAR, 6, 7), null, null, null));
        var stored = getCycle.get(created.id());

        assertThat(stored.startDate()).isEqualTo(LocalDate.of(YEAR, 6, 7));
        assertThat(stored.endDate()).isEqualTo(LocalDate.of(YEAR, 11, 6));
    }

    @Test
    void datesOfAnApprovedCourseEditionCannotBeChanged() {
        var ids = courseAndTerm();
        var created = createCycle.create(new CreateAcademicOfferingCycleRequest(null, ids[0], ids[1]));
        jdbcTemplate.update("update academic_offering_cycle set status = ? where id = ?",
                AcademicOfferingCycleStatus.APPROVED.name(), created.id());

        assertThatThrownBy(() -> changeCoursePeriod.changeCoursePeriod(created.id(),
                new UpdateCoursePeriodRequest(LocalDate.of(YEAR, 6, 7), null, null, null)))
                .isInstanceOf(CycleNotEditableException.class);
    }

    @Test
    void courseEditionKeepsTheModalityAndCapacityChosenWhenOpened() {
        var ids = courseAndTerm();

        var created = createCycle.create(new CreateAcademicOfferingCycleRequest(
                null, ids[0], ids[1], null, null, null, null, TeachingMode.HYBRID, 18));
        var stored = getCycle.get(created.id());

        assertThat(stored.teachingMode()).isEqualTo(TeachingMode.HYBRID.name());
        assertThat(stored.capacity()).isEqualTo(18);
    }

    @Test
    void careerCyclesRejectOwnDates() {
        var ids = courseAndTerm();
        long[] programId = new long[1];
        new TransactionTemplate(transactionManager).executeWithoutResult(status ->
                programId[0] = new CycleTestFixtures(entityManager).program().getId());

        assertThatThrownBy(() -> createCycle.create(new CreateAcademicOfferingCycleRequest(
                programId[0], null, ids[1], LocalDate.of(YEAR, 10, 15), null, null, null)))
                .isInstanceOf(CourseEditionDatesNotAllowedException.class);
    }
}
