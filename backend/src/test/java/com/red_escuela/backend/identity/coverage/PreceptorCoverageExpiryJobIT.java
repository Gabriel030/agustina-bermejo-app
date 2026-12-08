package com.red_escuela.backend.identity.coverage;

import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.PreceptorCoverageStatus;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.PreceptorCoverage;
import com.red_escuela.backend.identity.entity.PreceptorCoverageTarget;
import com.red_escuela.backend.identity.events.PreceptorCoverageExpiredEvent;
import com.red_escuela.backend.identity.repository.PreceptorAssignmentRepository;
import com.red_escuela.backend.identity.repository.PreceptorCoverageRepository;
import com.red_escuela.backend.identity.repository.PreceptorCoverageTargetRepository;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.identity.service.NotifyExpiredPreceptorCoveragesTransaction;
import com.red_escuela.backend.shared.time.ApplicationTime;
import com.red_escuela.backend.shared.time.MutableClock;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.event.EventListener;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@Import(PreceptorCoverageExpiryJobIT.EventRecorder.class)
class PreceptorCoverageExpiryJobIT extends AbstractIntegrationTest {

    private static final LocalDate STARTS_ON = LocalDate.of(2027, 5, 10);
    private static final LocalDate ENDS_ON = LocalDate.of(2027, 5, 20);

    @TestConfiguration
    static class EventRecorder {
        @Bean
        ExpiredEvents expiredEvents() {
            return new ExpiredEvents();
        }
    }

    static class ExpiredEvents {
        final List<PreceptorCoverageExpiredEvent> received = new ArrayList<>();

        @EventListener
        void on(PreceptorCoverageExpiredEvent event) {
            received.add(event);
        }
    }

    @Autowired private EntityManager entityManager;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PreceptorAssignmentRepository assignments;
    @Autowired private PreceptorCoverageRepository coverages;
    @Autowired private PreceptorCoverageTargetRepository coverageTargets;
    @Autowired private NotifyExpiredPreceptorCoveragesTransaction notifyExpiredCoverages;
    @Autowired private ExpiredEvents expiredEvents;

    private PreceptorCoverageFixtures fixtures;
    private PreceptorCoverage coverage;

    @BeforeEach
    void seed() {
        ApplicationTime.useClock(MutableClock.INSTANCE);
        MutableClock.INSTANCE.setDate(ENDS_ON);
        expiredEvents.received.clear();
        fixtures = new PreceptorCoverageFixtures(entityManager, roleRepository, assignments);
        Person holder = fixtures.person("PRECEPTOR");
        Person replacement = fixtures.person("PRECEPTOR");
        SubjectSection section = fixtures.subjectSection();
        fixtures.assignToSubjectSection(holder, section);
        coverage = coverages.saveAndFlush(PreceptorCoverage.builder().holderPersonId(holder.getId())
                .replacementPersonId(replacement.getId()).startsOn(STARTS_ON).endsOn(ENDS_ON)
                .status(PreceptorCoverageStatus.ACTIVE).createdBy(fixtures.actor().getId()).build());
        coverageTargets.saveAndFlush(PreceptorCoverageTarget.builder().coverageId(coverage.getId()).subjectSectionId(section.getId()).build());
    }

    @AfterEach
    void restoreClock() {
        MutableClock.INSTANCE.reset();
    }

    @Test
    void aCoverageIsNotAnnouncedOnItsLastDay() {
        assertThat(notifyExpiredCoverages.notifyExpiredCoverages()).isZero();
        assertThat(expiredEvents.received).isEmpty();
    }

    @Test
    void aCoverageIsAnnouncedOnceTheDayAfterItsEndAndRunningTheJobTwiceDoesNotRepeatIt() {
        MutableClock.INSTANCE.setDate(ENDS_ON.plusDays(1));

        assertThat(notifyExpiredCoverages.notifyExpiredCoverages()).isEqualTo(1);
        assertThat(notifyExpiredCoverages.notifyExpiredCoverages()).isZero();

        assertThat(expiredEvents.received).hasSize(1);
        PreceptorCoverageExpiredEvent event = expiredEvents.received.get(0);
        assertThat(event.coverageId()).isEqualTo(coverage.getId());
        assertThat(event.holderPersonId()).isEqualTo(coverage.getHolderPersonId());
        assertThat(event.targetCount()).isEqualTo(1);
        assertThat(event.endsOn()).isEqualTo(ENDS_ON);
        assertThat(coverages.findById(coverage.getId()).orElseThrow().getExpiryNotifiedAt()).isNotNull();
    }

    @Test
    void closedCoveragesAreNeverAnnounced() {
        coverage.setStatus(PreceptorCoverageStatus.ENDED_EARLY);
        coverage.setClosedBy(fixtures.actor().getId());
        coverage.setClosedAt(ApplicationTime.now());
        coverages.saveAndFlush(coverage);
        MutableClock.INSTANCE.setDate(ENDS_ON.plusDays(3));

        assertThat(notifyExpiredCoverages.notifyExpiredCoverages()).isZero();
        assertThat(expiredEvents.received).isEmpty();
    }
}
