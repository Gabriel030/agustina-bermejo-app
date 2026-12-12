package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycle;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.identity.api.PreceptorCoverageStudentCountPort;
import com.red_escuela.backend.identity.events.PreceptorTargetKind;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class PreceptorCoverageStudentCounterIT extends AbstractIntegrationTest {

    @Autowired private PreceptorCoverageStudentCountPort counter;
    @Autowired private EntityManager entityManager;

    @Test
    void sectionCountIncludesOnlyStudentsHoldingASeatAndOmitsEmptySections() {
        ProgramEnrollmentRaceFixtures fixtures = new ProgramEnrollmentRaceFixtures(entityManager);
        CycleTestFixtures cycleFixtures = fixtures.cycle();
        Program program = cycleFixtures.program();
        Term term = fixtures.term();
        AcademicOfferingCycle cycle = fixtures.cycleOf(program, term);
        Subject subject = cycleFixtures.subjectInPlanOf(program);
        SubjectSection crowded = fixtures.section(subject, term, cycle, 30);
        SubjectSection empty = fixtures.section(subject, term, cycle, 30);
        LocalDateTime now = LocalDateTime.now();
        for (EnrollmentStatus status : List.of(EnrollmentStatus.ENROLLED, EnrollmentStatus.IN_PROGRESS,
                EnrollmentStatus.WITHDRAWN, EnrollmentStatus.WAITLISTED)) {
            ProgramEnrollment programEnrollment = fixtures.programEnrollment(program);
            fixtures.sectionEnrollment(programEnrollment, crowded, status, now);
        }
        entityManager.flush();

        Map<Long, Integer> counts = counter.countStudents(PreceptorTargetKind.SUBJECT_SECTION, List.of(crowded.getId(), empty.getId()));

        assertThat(counts).containsExactly(Map.entry(crowded.getId(), 2));
    }

    @Test
    void anEmptyTargetListReturnsAnEmptyMap() {
        assertThat(counter.countStudents(PreceptorTargetKind.COURSE, List.of())).isEmpty();
    }
}
