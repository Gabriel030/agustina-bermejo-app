package com.red_escuela.backend.academicstructure.usecase.cycle;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.RequesterAuthentication;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.academicstructure.dto.ModifySectionRequest;
import com.red_escuela.backend.academicstructure.dto.ScheduleSlotRequest;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.entity.Classroom;
import com.red_escuela.backend.academicstructure.entity.SectionScheduleSlot;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.exception.SectionModificationCycleClosedException;
import com.red_escuela.backend.academicstructure.exception.SectionNotFoundException;
import com.red_escuela.backend.academicstructure.repository.CourseSectionModificationProposalRepository;
import com.red_escuela.backend.academicstructure.repository.CourseSubjectSectionRepository;
import com.red_escuela.backend.academicstructure.repository.SectionModificationProposalRepository;
import com.red_escuela.backend.academicstructure.repository.SectionScheduleSlotRepository;
import com.red_escuela.backend.academicstructure.repository.SubjectSectionRepository;
import com.red_escuela.backend.academicstructure.service.AcademicOfferingCycleReader;
import com.red_escuela.backend.academicstructure.service.SectionModificationRequestLister;
import com.red_escuela.backend.academicstructure.usecase.classroom.DeactivateClassroomUseCase;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.exception.ConflictException;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class CourseSectionModificationFlowIT extends AbstractIntegrationTest {

    @Autowired
    private RequestCourseSectionModificationUseCase requestModification;
    @Autowired
    private ApproveCourseSectionModificationUseCase approveModification;
    @Autowired
    private RejectCourseSectionModificationUseCase rejectModification;
    @Autowired
    private DeactivateClassroomUseCase deactivateClassroom;
    @Autowired
    private SectionScheduleSlotRepository slotRepository;
    @Autowired
    private CourseSubjectSectionRepository courseSectionRepository;
    @Autowired
    private SubjectSectionRepository subjectSectionRepository;
    @Autowired
    private CourseSectionModificationProposalRepository courseProposalRepository;
    @Autowired
    private SectionModificationProposalRepository subjectProposalRepository;
    @Autowired
    private AcademicOfferingCycleReader cycleReader;
    @Autowired
    private SectionModificationRequestLister requestLister;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private PlatformTransactionManager transactionManager;

    private Long cycleId;
    private Long sectionId;
    private Long currentClassroomId;
    private Long proposedClassroomId;
    private Long draftCycleSectionId;
    private Long subjectSectionWithoutCourseTwinId;

    @BeforeEach
    void seedCourseSectionWithOneMondaySlot() {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            var fixtures = new CycleTestFixtures(entityManager);
            var term = fixtures.term(2040 + (int) (System.nanoTime() % 50));
            var course = fixtures.course(term);
            var cycle = fixtures.courseCycle(course, term, AcademicOfferingCycleStatus.APPROVED);
            var section = fixtures.courseSection(course, term, cycle);
            RequesterAuthentication.authenticateNewRequester(entityManager);
            Classroom current = fixtures.classroom(30);
            Classroom proposed = fixtures.classroom(30);
            fixtures.courseSlot(section, current, DayOfWeek.MONDAY, LocalTime.of(18, 0), LocalTime.of(20, 0));
            var draftCourse = fixtures.course(term);
            var draftCycle = fixtures.courseCycle(draftCourse, term, AcademicOfferingCycleStatus.DRAFT);
            draftCycleSectionId = fixtures.courseSection(draftCourse, term, draftCycle).getId();
            cycleId = cycle.getId();
            sectionId = section.getId();
            currentClassroomId = current.getId();
            proposedClassroomId = proposed.getId();
        });
        subjectSectionWithoutCourseTwinId = new TransactionTemplate(transactionManager).execute(status -> {
            var fixtures = new CycleTestFixtures(entityManager);
            var term = fixtures.term(2040 + (int) (System.nanoTime() % 50));
            var cycle = fixtures.programCycle(fixtures.program(), term, AcademicOfferingCycleStatus.APPROVED);
            SubjectSection subjectSection = fixtures.section(fixtures.subject(), term, StatusType.ACTIVE, cycle);
            while (courseSectionRepository.existsById(subjectSection.getId())) {
                subjectSection = fixtures.section(fixtures.subject(), term, StatusType.ACTIVE, cycle);
            }
            return subjectSection.getId();
        });
    }

    @AfterEach
    void clearAuthentication() {
        RequesterAuthentication.clear();
    }

    private ModifySectionRequest tuesdayInProposedClassroom() {
        return new ModifySectionRequest(List.of(
                new ScheduleSlotRequest(proposedClassroomId, DayOfWeek.TUESDAY, LocalTime.of(10, 0), LocalTime.of(12, 0))));
    }

    private List<SectionScheduleSlot> liveSlots() {
        return new TransactionTemplate(transactionManager).execute(status -> {
            var slots = slotRepository.findByCourseSectionId(sectionId);
            slots.forEach(slot -> slot.getClassroom().getId());
            return slots;
        });
    }

    @Test
    void requestingAModificationLeavesTheLiveScheduleUntouchedUntilApproval() {
        requestModification.requestModification(sectionId, tuesdayInProposedClassroom());

        assertThat(liveSlots()).singleElement().satisfies(slot -> {
            assertThat(slot.getDayOfWeek()).isEqualTo(DayOfWeek.MONDAY);
            assertThat(slot.getClassroom().getId()).isEqualTo(currentClassroomId);
        });
        assertThat(courseSectionRepository.findById(sectionId)).get().satisfies(section -> assertThat(section.isPendingApproval()).isTrue());
    }

    @Test
    void approvingAModificationReplacesTheScheduleWithTheProposedSlots() {
        requestModification.requestModification(sectionId, tuesdayInProposedClassroom());

        approveModification.approveModification(sectionId);

        assertThat(liveSlots()).singleElement().satisfies(slot -> {
            assertThat(slot.getDayOfWeek()).isEqualTo(DayOfWeek.TUESDAY);
            assertThat(slot.getClassroom().getId()).isEqualTo(proposedClassroomId);
        });
        assertThat(courseSectionRepository.findById(sectionId)).get().satisfies(section -> assertThat(section.isPendingApproval()).isFalse());
    }

    @Test
    void rejectingAModificationKeepsTheOriginalScheduleAndClearsThePendingFlag() {
        requestModification.requestModification(sectionId, tuesdayInProposedClassroom());

        rejectModification.rejectModification(sectionId, "classroom reserved for exams");

        assertThat(liveSlots()).singleElement().satisfies(slot -> {
            assertThat(slot.getDayOfWeek()).isEqualTo(DayOfWeek.MONDAY);
            assertThat(slot.getClassroom().getId()).isEqualTo(currentClassroomId);
        });
        assertThat(courseSectionRepository.findById(sectionId)).get().satisfies(section -> assertThat(section.isPendingApproval()).isFalse());
    }

    @Test
    void requestingTwiceWhileAModificationIsPendingIsAConflict() {
        requestModification.requestModification(sectionId, tuesdayInProposedClassroom());

        assertThatThrownBy(() -> requestModification.requestModification(sectionId, tuesdayInProposedClassroom()))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void requestingOnACycleThatIsNotApprovedIsRejected() {
        assertThatThrownBy(() -> requestModification.requestModification(draftCycleSectionId, tuesdayInProposedClassroom()))
                .isInstanceOf(SectionModificationCycleClosedException.class);
    }

    @Test
    void approvingOrRejectingWithoutAPendingModificationIsAConflict() {
        assertThatThrownBy(() -> approveModification.approveModification(sectionId)).isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> rejectModification.rejectModification(sectionId, "x")).isInstanceOf(ConflictException.class);
    }

    @Test
    void aCourseRequestNeverReachesASubjectSectionThatSharesTheId() {
        assertThatThrownBy(() -> requestModification.requestModification(subjectSectionWithoutCourseTwinId, tuesdayInProposedClassroom()))
                .isInstanceOf(SectionNotFoundException.class);

        assertThat(subjectProposalRepository.findFirstBySubjectSectionIdOrderByIdDesc(subjectSectionWithoutCourseTwinId)).isEmpty();
        assertThat(subjectSectionRepository.findById(subjectSectionWithoutCourseTwinId))
                .get().satisfies(section -> assertThat(section.isPendingApproval()).isFalse());
    }

    @Test
    void aCourseDecisionNeverReachesASubjectSectionThatSharesTheId() {
        assertThatThrownBy(() -> approveModification.approveModification(subjectSectionWithoutCourseTwinId))
                .isInstanceOf(SectionNotFoundException.class);
        assertThatThrownBy(() -> rejectModification.rejectModification(subjectSectionWithoutCourseTwinId, "x"))
                .isInstanceOf(SectionNotFoundException.class);
    }

    @Test
    void theCourseRequestIsStoredAgainstTheCourseSectionOnly() {
        requestModification.requestModification(sectionId, tuesdayInProposedClassroom());

        assertThat(courseProposalRepository.findLatestByCourseSectionIds(List.of(sectionId))).singleElement()
                .satisfies(proposal -> assertThat(proposal.isPending()).isTrue());
        assertThat(subjectProposalRepository.findFirstBySubjectSectionIdOrderByIdDesc(sectionId)).isEmpty();
    }

    @Test
    void thePendingListMarksTheRequestAsACourseRequest() {
        requestModification.requestModification(sectionId, tuesdayInProposedClassroom());

        assertThat(requestLister.listPendingRequests())
                .filteredOn(request -> request.sectionId().equals(sectionId) && request.sectionKind() == SectionKind.COURSE)
                .singleElement()
                .satisfies(request -> {
                    assertThat(request.cycleId()).isEqualTo(cycleId);
                    assertThat(request.currentSlots()).singleElement().extracting("dayOfWeek").isEqualTo("MONDAY");
                    assertThat(request.proposedSlots()).singleElement().extracting("dayOfWeek").isEqualTo("TUESDAY");
                });
    }

    @Test
    void theCycleReadShowsThePendingProposalAndThenTheRejectionReason() {
        requestModification.requestModification(sectionId, tuesdayInProposedClassroom());

        var pending = cycleReader.listCycleSections(cycleId).get(0);
        assertThat(pending.pendingApproval()).isTrue();
        assertThat(pending.pendingModification().slots()).singleElement().extracting("dayOfWeek").isEqualTo("TUESDAY");

        rejectModification.rejectModification(sectionId, "classroom reserved for exams");

        var rejected = cycleReader.listCycleSections(cycleId).get(0);
        assertThat(rejected.pendingModification()).isNull();
        assertThat(rejected.lastRejectionReason()).isEqualTo("classroom reserved for exams");
    }

    @Test
    void aClassroomWithAPendingCourseProposalCannotBeDeactivated() {
        requestModification.requestModification(sectionId, tuesdayInProposedClassroom());

        assertThatThrownBy(() -> deactivateClassroom.deactivate(proposedClassroomId)).isInstanceOf(ConflictException.class);
    }
}
