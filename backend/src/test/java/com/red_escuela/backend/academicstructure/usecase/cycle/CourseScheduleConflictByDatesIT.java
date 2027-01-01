package com.red_escuela.backend.academicstructure.usecase.cycle;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.dto.CreateAcademicOfferingCycleRequest;
import com.red_escuela.backend.academicstructure.dto.CreateCycleSectionRequest;
import com.red_escuela.backend.academicstructure.dto.ScheduleSlotRequest;
import com.red_escuela.backend.academicstructure.dto.UpdateCourseEditionRequest;
import com.red_escuela.backend.academicstructure.dto.UpdateCoursePeriodRequest;
import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.entity.CourseSubject;
import com.red_escuela.backend.academicstructure.domain.SectionShift;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.academicstructure.exception.InstructorScheduleConflictException;
import com.red_escuela.backend.academicstructure.exception.SectionScheduleConflictException;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.testsupport.HolidayFixtures;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class CourseScheduleConflictByDatesIT extends AbstractIntegrationTest {

    private static final int YEAR = 2043;

    @Autowired
    private CreateAcademicOfferingCycleUseCase createCycle;

    @Autowired
    private CreateCycleSectionUseCase createSection;

    @Autowired
    private ChangeCoursePeriodUseCase changeCoursePeriod;

    @Autowired
    private ChangeCourseEditionSettingsUseCase changeSettings;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private long termId;
    private long classroomId;
    private long otherClassroomId;
    private long instructorId;

    private record Edition(long cycleId, long sectionId) {
    }

    @BeforeEach
    void seedTermAndRooms() {
        inTransaction(() -> {
            var fixtures = new CycleTestFixtures(entityManager);
            termId = fixtures.term(YEAR).getId();
            HolidayFixtures.ensureHolidaysLoaded(entityManager, YEAR, YEAR + 1);
            classroomId = fixtures.classroom(30).getId();
            otherClassroomId = fixtures.classroom(30).getId();
            instructorId = fixtures.instructor().getId();
            SecurityContextHolder.getContext().setAuthentication(
                    new TestingAuthenticationToken(String.valueOf(fixtures.person().getId()), null));
        });
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void coursesWithDisjointDatesShareClassroomTimeAndInstructorOnceActive() {
        var march = openEdition(3, classroomId);
        var june = openEdition(6, classroomId);

        assertThatCode(() -> {
            activateWithInstructor(march);
            activateWithInstructor(june);
        }).doesNotThrowAnyException();
    }

    @Test
    void coursesWithOverlappingDatesCannotShareClassroomAndTime() {
        openEdition(3, classroomId);

        assertThatThrownBy(() -> openEdition(5, classroomId))
                .isInstanceOf(SectionScheduleConflictException.class);
    }

    @Test
    void movingAnEditionOntoAnOccupiedClassroomIsRejected() {
        openEdition(3, classroomId);
        var september = openEdition(9, classroomId);

        assertThatThrownBy(() -> moveTo(september, 4))
                .isInstanceOf(SectionScheduleConflictException.class);
        assertThat(startDateOf(september)).isEqualTo(LocalDate.of(YEAR, 9, 1));
    }

    @Test
    void movingAnEditionOntoABusyInstructorIsRejected() {
        activateWithInstructor(openEdition(3, classroomId));
        var september = openEdition(9, otherClassroomId);
        activateWithInstructor(september);
        jdbcTemplate.update("update academic_offering_cycle set status = 'DRAFT' where id = ?", september.cycleId());

        assertThatThrownBy(() -> moveTo(september, 4))
                .isInstanceOf(InstructorScheduleConflictException.class);
        assertThatThrownBy(() -> jdbcTemplate.update(
                "update academic_offering_cycle set start_date = ? where id = ?", LocalDate.of(YEAR, 4, 1), september.cycleId()))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void editingTheDatesOfAnEditionOntoAnOccupiedClassroomIsRejected() {
        openEdition(3, classroomId);
        var september = openEdition(9, classroomId);

        assertThatThrownBy(() -> changeSettings.changeCourseEditionSettings(september.cycleId(),
                new UpdateCourseEditionRequest(null, null, LocalDate.of(YEAR, 4, 1), null, null, null)))
                .isInstanceOf(SectionScheduleConflictException.class);
        assertThat(startDateOf(september)).isEqualTo(LocalDate.of(YEAR, 9, 1));
    }

    private Edition openEdition(int startMonth, long roomId) {
        long[] ids = new long[2];
        inTransaction(() -> {
            var course = Course.builder().name("Curso de prueba " + startMonth + " " + System.nanoTime()).durationMonths(3)
                    .term(entityManager.getReference(Term.class, termId))
                    .isActive(StatusType.ACTIVE).build();
            entityManager.persist(course);
            var module = new CourseSubject();
            module.setCourse(course);
            module.setName("Módulo " + System.nanoTime());
            module.setStatus(StatusType.ACTIVE);
            entityManager.persist(module);
            ids[0] = course.getId();
            ids[1] = module.getId();
        });
        long cycleId = createCycle.create(new CreateAcademicOfferingCycleRequest(
                null, ids[0], termId, LocalDate.of(YEAR, startMonth, 1), null, null, null)).id();
        long sectionId = createSection.createSection(cycleId, new CreateCycleSectionRequest(
                "Comisión " + System.nanoTime(), null, ids[1], 20,
                List.of(new ScheduleSlotRequest(roomId, DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.of(10, 0))), null, SectionShift.MORNING, null));
        return new Edition(cycleId, sectionId);
    }

    private void activateWithInstructor(Edition edition) {
        jdbcTemplate.update("insert into course_section_instructor (course_section_id, instructor_id, role) "
                + "values (?, ?, 'LEAD')", edition.sectionId(), instructorId);
        jdbcTemplate.update("update course_section set status = 'ACTIVE' where id = ?", edition.sectionId());
    }

    private void moveTo(Edition edition, int startMonth) {
        changeCoursePeriod.changeCoursePeriod(edition.cycleId(),
                new UpdateCoursePeriodRequest(LocalDate.of(YEAR, startMonth, 1), null, null, null));
    }

    private LocalDate startDateOf(Edition edition) {
        return jdbcTemplate.queryForObject("select start_date from academic_offering_cycle where id = ?",
                LocalDate.class, edition.cycleId());
    }

    private void inTransaction(Runnable work) {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> work.run());
    }
}
