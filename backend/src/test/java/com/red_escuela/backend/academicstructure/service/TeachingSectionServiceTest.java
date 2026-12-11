package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.entity.Instructor;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.academicstructure.dto.TeachingSectionResponse;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class TeachingSectionServiceTest extends AbstractIntegrationTest {

    @Autowired
    private TeachingSectionService teachingSectionService;

    @Autowired
    private EntityManager entityManager;

    private CycleTestFixtures fixtures;

    @BeforeEach
    void setUp() {
        fixtures = new CycleTestFixtures(entityManager);
    }

    private SubjectSection leadSectionInCycle(Instructor instructor, Term term, AcademicOfferingCycleStatus cycleStatus, StatusType sectionStatus) {
        var cycle = fixtures.programCycle(fixtures.program(), term, cycleStatus);
        SubjectSection section = fixtures.section(fixtures.subject(), term, sectionStatus, cycle);
        fixtures.assignLead(section, instructor);
        return section;
    }

    @Test
    void sectionsOfCyclesNotYetApprovedAreNotListedAsTheInstructorsOwn() {
        Instructor instructor = fixtures.instructor();
        Term term = fixtures.term(2027);
        leadSectionInCycle(instructor, term, AcademicOfferingCycleStatus.DRAFT, StatusType.INACTIVE);
        leadSectionInCycle(instructor, term, AcademicOfferingCycleStatus.PENDING_APPROVAL, StatusType.INACTIVE);
        leadSectionInCycle(instructor, term, AcademicOfferingCycleStatus.REJECTED, StatusType.INACTIVE);
        fixtures.flushAndClear();

        assertThat(teachingSectionService.listByInstructor(instructor.getId())).isEmpty();
    }

    @Test
    void sectionsOfApprovedCyclesAndSectionsOutsideAnyCycleAreListed() {
        Instructor instructor = fixtures.instructor();
        Term term = fixtures.term(2027);
        SubjectSection approved = leadSectionInCycle(instructor, term, AcademicOfferingCycleStatus.APPROVED, StatusType.ACTIVE);
        SubjectSection standalone = fixtures.section(fixtures.subject(), term, StatusType.ACTIVE, null);
        fixtures.assignLead(standalone, instructor);
        fixtures.flushAndClear();

        assertThat(teachingSectionService.listByInstructor(instructor.getId()))
                .extracting(TeachingSectionResponse::id)
                .containsExactlyInAnyOrder(approved.getId(), standalone.getId());
    }

    @Test
    void listedSectionCarriesCodeRoleOfferingScheduleAndOpenClosure() {
        Instructor instructor = fixtures.instructor();
        Term term = fixtures.term(2027);
        var program = fixtures.program();
        var cycle = fixtures.programCycle(program, term, AcademicOfferingCycleStatus.APPROVED);
        SubjectSection section = fixtures.section(fixtures.subject(), term, StatusType.ACTIVE, cycle);
        entityManager.createQuery("update SubjectSection s set s.code = :code where s.id = :id")
                .setParameter("code", "DM01-2027A-01")
                .setParameter("id", section.getId())
                .executeUpdate();
        fixtures.assignLead(section, instructor);
        fixtures.slot(section, fixtures.classroom(30), DayOfWeek.MONDAY, LocalTime.of(18, 0), LocalTime.of(20, 0));
        fixtures.flushAndClear();

        TeachingSectionResponse listed = teachingSectionService.listByInstructor(instructor.getId()).getFirst();

        assertThat(listed.code()).isEqualTo("DM01-2027A-01");
        assertThat(listed.instructorRole()).isEqualTo("LEAD");
        assertThat(listed.offeringName()).isEqualTo(program.getName());
        assertThat(listed.slots()).extracting(slot -> slot.dayOfWeek()).containsExactly(DayOfWeek.MONDAY);
        assertThat(listed.closed()).isFalse();
    }
}
