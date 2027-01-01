package com.red_escuela.backend.academicstructure.usecase.cycle;

import com.red_escuela.backend.academicstructure.api.TermPeriodView;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.testsupport.TermFixtures;
import com.red_escuela.backend.academicstructure.api.SectionEvaluationSetupPort;
import com.red_escuela.backend.academicstructure.domain.SectionShift;
import com.red_escuela.backend.academicstructure.exception.SectionShiftRequiredException;
import com.red_escuela.backend.academicstructure.exception.SlotOutsideShiftException;
import com.red_escuela.backend.academicstructure.dto.CreateCycleSectionRequest;
import com.red_escuela.backend.academicstructure.service.SectionIdentityAssigner;
import com.red_escuela.backend.academicstructure.service.SectionShiftSlotGuard;
import com.red_escuela.backend.academicstructure.dto.ScheduleSlotRequest;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycle;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.entity.Classroom;
import com.red_escuela.backend.academicstructure.entity.CourseSubject;
import com.red_escuela.backend.academicstructure.entity.CourseSubjectSection;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.SectionScheduleSlot;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.SubjectStatus;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.academicstructure.exception.ClassroomNotFoundException;
import com.red_escuela.backend.academicstructure.exception.CourseSubjectNotFoundException;
import com.red_escuela.backend.academicstructure.exception.CycleNotEditableException;
import com.red_escuela.backend.academicstructure.exception.CycleNotFoundException;
import com.red_escuela.backend.academicstructure.exception.SectionCapacityExceedsClassroomException;
import com.red_escuela.backend.academicstructure.api.SubjectNotFoundException;
import com.red_escuela.backend.academicstructure.exception.SubjectNotOpenableForSectionsException;
import com.red_escuela.backend.academicstructure.repository.AcademicOfferingCycleRepository;
import com.red_escuela.backend.academicstructure.repository.ClassroomRepository;
import com.red_escuela.backend.academicstructure.repository.CourseSubjectRepository;
import com.red_escuela.backend.academicstructure.repository.CourseSubjectSectionRepository;
import com.red_escuela.backend.academicstructure.repository.SectionScheduleSlotRepository;
import com.red_escuela.backend.academicstructure.repository.SubjectRepository;
import com.red_escuela.backend.academicstructure.repository.SubjectSectionRepository;
import com.red_escuela.backend.academicstructure.service.CreateCycleSectionTransaction;
import com.red_escuela.backend.academicstructure.service.CycleSectionAbsenceLimitAssigner;
import com.red_escuela.backend.academicstructure.service.SectionConflictChecker;
import com.red_escuela.backend.shared.domain.StatusType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreateCycleSectionServiceTest {

    private static final Long CYCLE_ID = 4L;
    private static final Long CLASSROOM_ID = 9L;

    @Mock
    private AcademicOfferingCycleRepository cycleRepository;
    @Mock
    private SubjectRepository subjectRepository;
    @Mock
    private com.red_escuela.backend.academicstructure.repository.ProgramSubjectRepository programSubjectRepository;
    @Mock
    private com.red_escuela.backend.academicstructure.api.CurrentCurriculumPlanProvider currentPlanProvider;
    @Mock
    private com.red_escuela.backend.academicstructure.repository.CurriculumPlanRepository curriculumPlanRepository;
    @Mock
    private CourseSubjectRepository courseSubjectRepository;
    @Mock
    private SubjectSectionRepository subjectSectionRepository;
    @Mock
    private CourseSubjectSectionRepository courseSectionRepository;
    @Mock
    private ClassroomRepository classroomRepository;
    @Mock
    private SectionScheduleSlotRepository slotRepository;
    @Mock
    private SectionConflictChecker conflictChecker;
    @Mock
    private SectionIdentityAssigner identityAssigner;
    @Mock
    private SectionShiftSlotGuard shiftSlotGuard;
    @Mock
    private SectionEvaluationSetupPort evaluationSetupPort;

    private CreateCycleSectionService service;
    private Term term;
    private AcademicOfferingCycle programCycle;
    private AcademicOfferingCycle courseCycle;

    @BeforeEach
    void setUp() {
        service = new CreateCycleSectionService(new CreateCycleSectionTransaction(cycleRepository, subjectRepository, courseSubjectRepository,
                subjectSectionRepository, courseSectionRepository, classroomRepository, slotRepository, conflictChecker,
                new CycleSectionAbsenceLimitAssigner(), identityAssigner, shiftSlotGuard,
                new com.red_escuela.backend.academicstructure.service.TermOfferingGuard(java.time.Clock.systemDefaultZone()), evaluationSetupPort,
                new com.red_escuela.backend.academicstructure.service.SubjectOfferingGuard(programSubjectRepository, currentPlanProvider, curriculumPlanRepository)));
        com.red_escuela.backend.academicstructure.entity.CurriculumPlan currentPlan = new com.red_escuela.backend.academicstructure.entity.CurriculumPlan();
        currentPlan.setId(50L);
        currentPlan.setVersionNumber(1);
        org.mockito.Mockito.lenient().when(currentPlanProvider.findCurrentPlanOf(any())).thenReturn(Optional.of(currentPlan));
        org.mockito.Mockito.lenient().when(programSubjectRepository.findByPlanIdAndSubjectId(any(), any()))
                .thenReturn(Optional.of(new com.red_escuela.backend.academicstructure.entity.ProgramSubject()));
        term = TermFixtures.newTerm();
        term.setStatus(com.red_escuela.backend.shared.domain.StatusType.ACTIVE);
        term.setId(2L);
        programCycle = new AcademicOfferingCycle();
        programCycle.setTerm(term);
        programCycle.setProgram(Program.builder().id(1L).build());
        courseCycle = new AcademicOfferingCycle();
        courseCycle.setTerm(term);
    }

    private ScheduleSlotRequest slot(DayOfWeek day) {
        return new ScheduleSlotRequest(CLASSROOM_ID, day, LocalTime.of(8, 0), LocalTime.of(12, 0));
    }

    private Classroom classroom(int capacity) {
        var classroom = new Classroom();
        classroom.setId(CLASSROOM_ID);
        classroom.setCapacity(capacity);
        return classroom;
    }

    private Subject subject(SubjectStatus status) {
        var subject = new Subject();
        subject.setStatus(status);
        return subject;
    }

    private void persistSubjectSections() {
        when(subjectSectionRepository.save(any(SubjectSection.class))).thenAnswer(invocation -> {
            SubjectSection saved = invocation.getArgument(0);
            saved.setId(100L);
            return saved;
        });
    }

    private void persistCourseSections() {
        when(courseSectionRepository.save(any(CourseSubjectSection.class))).thenAnswer(invocation -> {
            CourseSubjectSection saved = invocation.getArgument(0);
            saved.setId(200L);
            return saved;
        });
    }

    @Test
    void unknownCycleFailsWithCycleNotFound() {
        when(cycleRepository.findById(CYCLE_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createSection(CYCLE_ID, request("A", 1L, null, 10, null)))
                .isInstanceOf(CycleNotFoundException.class);

        verifyNoInteractions(subjectSectionRepository, courseSectionRepository);
    }

    @Test
    void pendingApprovalCycleDoesNotAcceptNewSections() {
        programCycle.setStatus(AcademicOfferingCycleStatus.PENDING_APPROVAL);
        when(cycleRepository.findById(CYCLE_ID)).thenReturn(Optional.of(programCycle));

        assertThatThrownBy(() -> service.createSection(CYCLE_ID, request("A", 1L, null, 10, null)))
                .isInstanceOf(CycleNotEditableException.class);

        verifyNoInteractions(subjectRepository, subjectSectionRepository);
    }

    @Test
    void approvedCycleDoesNotAcceptNewSections() {
        courseCycle.setStatus(AcademicOfferingCycleStatus.APPROVED);
        when(cycleRepository.findById(CYCLE_ID)).thenReturn(Optional.of(courseCycle));

        assertThatThrownBy(() -> service.createSection(CYCLE_ID, request("A", null, 1L, 10, null)))
                .isInstanceOf(CycleNotEditableException.class);

        verifyNoInteractions(courseSubjectRepository, courseSectionRepository);
    }

    @Test
    void programCycleSectionIsCreatedInactiveInTheCycleTermWithoutSlots() {
        var subject = subject(SubjectStatus.ACTIVE);
        when(cycleRepository.findById(CYCLE_ID)).thenReturn(Optional.of(programCycle));
        when(subjectRepository.findById(1L)).thenReturn(Optional.of(subject));
        persistSubjectSections();

        var id = service.createSection(CYCLE_ID, request("Commission A", 1L, null, 25, null));

        assertThat(id).isEqualTo(100L);
        var captor = ArgumentCaptor.forClass(SubjectSection.class);
        verify(subjectSectionRepository).save(captor.capture());
        var saved = captor.getValue();
        assertThat(saved.getName()).isEqualTo("Commission A");
        assertThat(saved.getSubject()).isSameAs(subject);
        assertThat(saved.getTerm()).isSameAs(term);
        assertThat(saved.getCapacity()).isEqualTo(25);
        assertThat(saved.getStatus()).isEqualTo(StatusType.INACTIVE);
        assertThat(saved.getAcademicOfferingCycle()).isSameAs(programCycle);
        assertThat(saved.getCreatedAt()).isNotNull();
        verifyNoInteractions(slotRepository, courseSectionRepository);
    }

    @Test
    void programCycleSectionCreatesItsEvaluationConfigDraft() {
        when(cycleRepository.findById(CYCLE_ID)).thenReturn(Optional.of(programCycle));
        when(subjectRepository.findById(1L)).thenReturn(Optional.of(subject(SubjectStatus.ACTIVE)));
        persistSubjectSections();

        service.createSection(CYCLE_ID, request("Commission A", 1L, null, 25, null));

        var captor = ArgumentCaptor.forClass(SubjectSection.class);
        verify(evaluationSetupPort).createInitialEvaluationDraft(captor.capture());
        assertThat(captor.getValue().getId()).isEqualTo(100L);
    }

    @Test
    void programCycleSectionPersistsTheRequestedMaxAbsencePercent() {
        when(cycleRepository.findById(CYCLE_ID)).thenReturn(Optional.of(programCycle));
        when(subjectRepository.findById(1L)).thenReturn(Optional.of(subject(SubjectStatus.ACTIVE)));
        persistSubjectSections();

        service.createSection(CYCLE_ID, request("A", 1L, null, 25, null, Percentage.ofPoints(new BigDecimal("25"))));

        var captor = ArgumentCaptor.forClass(SubjectSection.class);
        verify(subjectSectionRepository).save(captor.capture());
        assertThat(captor.getValue().getMaxAbsenceRate()).isEqualTo(Percentage.ofPoints(new BigDecimal("25")));
    }

    @Test
    void programCycleSectionWithoutMaxAbsencePercentHasNoLimit() {
        when(cycleRepository.findById(CYCLE_ID)).thenReturn(Optional.of(programCycle));
        when(subjectRepository.findById(1L)).thenReturn(Optional.of(subject(SubjectStatus.ACTIVE)));
        persistSubjectSections();

        service.createSection(CYCLE_ID, request("A", 1L, null, 25, null));

        var captor = ArgumentCaptor.forClass(SubjectSection.class);
        verify(subjectSectionRepository).save(captor.capture());
        assertThat(captor.getValue().getMaxAbsenceRate()).isNull();
    }

    @Test
    void programCycleSectionWithSlotsPersistsEachSlotLinkedToTheSection() {
        when(cycleRepository.findById(CYCLE_ID)).thenReturn(Optional.of(programCycle));
        when(subjectRepository.findById(1L)).thenReturn(Optional.of(subject(SubjectStatus.ACTIVE)));
        when(classroomRepository.findById(CLASSROOM_ID)).thenReturn(Optional.of(classroom(25)));
        persistSubjectSections();

        service.createSection(CYCLE_ID, request("A", 1L, null, 25,
                List.of(slot(DayOfWeek.MONDAY), slot(DayOfWeek.TUESDAY))));

        verify(conflictChecker).checkClassroomAvailability(period(), CLASSROOM_ID, DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.of(12, 0));
        verify(conflictChecker).checkClassroomAvailability(period(), CLASSROOM_ID, DayOfWeek.TUESDAY, LocalTime.of(8, 0), LocalTime.of(12, 0));
        var captor = ArgumentCaptor.forClass(SectionScheduleSlot.class);
        verify(slotRepository, times(2)).saveAndFlush(captor.capture());
        assertThat(captor.getAllValues()).extracting(SectionScheduleSlot::getDayOfWeek)
                .containsExactly(DayOfWeek.MONDAY, DayOfWeek.TUESDAY);
        assertThat(captor.getAllValues()).allSatisfy(saved -> {
            assertThat(saved.getSubjectSection().getId()).isEqualTo(100L);
            assertThat(saved.getCourseSection()).isNull();
            assertThat(saved.getClassroom().getId()).isEqualTo(CLASSROOM_ID);
            assertThat(saved.getStartTime()).isEqualTo(LocalTime.of(8, 0));
            assertThat(saved.getEndTime()).isEqualTo(LocalTime.of(12, 0));
        });
    }

    @Test
    void programCycleWithUnknownSubjectFailsWithSubjectNotFound() {
        when(cycleRepository.findById(CYCLE_ID)).thenReturn(Optional.of(programCycle));
        when(subjectRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createSection(CYCLE_ID, request("A", 1L, null, 10, null)))
                .isInstanceOf(SubjectNotFoundException.class);

        verifyNoInteractions(subjectSectionRepository);
    }

    @Test
    void programCycleWithDraftSubjectCannotOpenSections() {
        when(cycleRepository.findById(CYCLE_ID)).thenReturn(Optional.of(programCycle));
        when(subjectRepository.findById(1L)).thenReturn(Optional.of(subject(SubjectStatus.DRAFT)));

        assertThatThrownBy(() -> service.createSection(CYCLE_ID, request("A", 1L, null, 10, null)))
                .isInstanceOf(SubjectNotOpenableForSectionsException.class);

        verifyNoInteractions(subjectSectionRepository);
    }

    @Test
    void programCycleSlotWithUnknownClassroomFailsWithClassroomNotFound() {
        when(cycleRepository.findById(CYCLE_ID)).thenReturn(Optional.of(programCycle));
        when(subjectRepository.findById(1L)).thenReturn(Optional.of(subject(SubjectStatus.ACTIVE)));
        when(classroomRepository.findById(CLASSROOM_ID)).thenReturn(Optional.empty());
        persistSubjectSections();

        assertThatThrownBy(() -> service.createSection(CYCLE_ID,
                request("A", 1L, null, 10, List.of(slot(DayOfWeek.MONDAY)))))
                .isInstanceOf(ClassroomNotFoundException.class);

        verify(slotRepository, never()).saveAndFlush(any());
    }

    @Test
    void programCycleSlotInAClassroomTooSmallIsRejected() {
        when(cycleRepository.findById(CYCLE_ID)).thenReturn(Optional.of(programCycle));
        when(subjectRepository.findById(1L)).thenReturn(Optional.of(subject(SubjectStatus.ACTIVE)));
        when(classroomRepository.findById(CLASSROOM_ID)).thenReturn(Optional.of(classroom(9)));
        persistSubjectSections();

        assertThatThrownBy(() -> service.createSection(CYCLE_ID,
                request("A", 1L, null, 10, List.of(slot(DayOfWeek.MONDAY)))))
                .isInstanceOf(SectionCapacityExceedsClassroomException.class);

        verify(slotRepository, never()).saveAndFlush(any());
    }

    @Test
    void programCycleSlotConflictPropagatesAndSavesNoSlot() {
        when(cycleRepository.findById(CYCLE_ID)).thenReturn(Optional.of(programCycle));
        when(subjectRepository.findById(1L)).thenReturn(Optional.of(subject(SubjectStatus.ACTIVE)));
        when(classroomRepository.findById(CLASSROOM_ID)).thenReturn(Optional.of(classroom(10)));
        persistSubjectSections();
        doThrow(new IllegalStateException("occupied")).when(conflictChecker)
                .checkClassroomAvailability(period(), CLASSROOM_ID, DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.of(12, 0));

        assertThatThrownBy(() -> service.createSection(CYCLE_ID,
                request("A", 1L, null, 10, List.of(slot(DayOfWeek.MONDAY)))))
                .isInstanceOf(IllegalStateException.class);

        verify(slotRepository, never()).saveAndFlush(any());
    }

    @Test
    void courseCycleSectionCreatesItsEvaluationConfigDraft() {
        when(cycleRepository.findById(CYCLE_ID)).thenReturn(Optional.of(courseCycle));
        when(courseSubjectRepository.findById(3L)).thenReturn(Optional.of(new CourseSubject()));
        persistCourseSections();

        service.createSection(CYCLE_ID, request("Commission B", null, 3L, 18, null));

        var captor = ArgumentCaptor.forClass(CourseSubjectSection.class);
        verify(evaluationSetupPort).createInitialEvaluationDraftForCourseSection(captor.capture());
        assertThat(captor.getValue().getId()).isEqualTo(200L);
    }

    @Test
    void courseCycleSectionPersistsTheRequestedMaxAbsencePercent() {
        when(cycleRepository.findById(CYCLE_ID)).thenReturn(Optional.of(courseCycle));
        when(courseSubjectRepository.findById(3L)).thenReturn(Optional.of(new CourseSubject()));
        persistCourseSections();

        service.createSection(CYCLE_ID, request("Commission B", null, 3L, 18, null, Percentage.ofPoints(new BigDecimal("30"))));

        var captor = ArgumentCaptor.forClass(CourseSubjectSection.class);
        verify(courseSectionRepository).save(captor.capture());
        assertThat(captor.getValue().getMaxAbsenceRate()).isEqualTo(Percentage.ofPoints(new BigDecimal("30")));
    }

    @Test
    void courseCycleSectionIsCreatedInactiveForTheCourseSubject() {
        var courseSubject = new CourseSubject();
        when(cycleRepository.findById(CYCLE_ID)).thenReturn(Optional.of(courseCycle));
        when(courseSubjectRepository.findById(3L)).thenReturn(Optional.of(courseSubject));
        persistCourseSections();

        var id = service.createSection(CYCLE_ID, request("Commission B", null, 3L, 18, null));

        assertThat(id).isEqualTo(200L);
        var captor = ArgumentCaptor.forClass(CourseSubjectSection.class);
        verify(courseSectionRepository).save(captor.capture());
        var saved = captor.getValue();
        assertThat(saved.getName()).isEqualTo("Commission B");
        assertThat(saved.getCourseSubject()).isSameAs(courseSubject);
        assertThat(saved.getTerm()).isSameAs(term);
        assertThat(saved.getCapacity()).isEqualTo(18);
        assertThat(saved.getStatus()).isEqualTo(StatusType.INACTIVE);
        assertThat(saved.getAcademicOfferingCycle()).isSameAs(courseCycle);
        assertThat(saved.getCreatedAt()).isNotNull();
        verifyNoInteractions(subjectRepository, subjectSectionRepository, slotRepository);
    }

    @Test
    void courseCycleSectionWithSlotsLinksTheSlotsToTheCourseSection() {
        when(cycleRepository.findById(CYCLE_ID)).thenReturn(Optional.of(courseCycle));
        when(courseSubjectRepository.findById(3L)).thenReturn(Optional.of(new CourseSubject()));
        when(classroomRepository.findById(CLASSROOM_ID)).thenReturn(Optional.of(classroom(18)));
        persistCourseSections();

        service.createSection(CYCLE_ID, request("B", null, 3L, 18, List.of(slot(DayOfWeek.FRIDAY))));

        verify(conflictChecker).checkClassroomAvailability(period(), CLASSROOM_ID, DayOfWeek.FRIDAY, LocalTime.of(8, 0), LocalTime.of(12, 0));
        var captor = ArgumentCaptor.forClass(SectionScheduleSlot.class);
        verify(slotRepository).saveAndFlush(captor.capture());
        var saved = captor.getValue();
        assertThat(saved.getCourseSection().getId()).isEqualTo(200L);
        assertThat(saved.getSubjectSection()).isNull();
        assertThat(saved.getDayOfWeek()).isEqualTo(DayOfWeek.FRIDAY);
        assertThat(saved.getStartTime()).isEqualTo(LocalTime.of(8, 0));
        assertThat(saved.getEndTime()).isEqualTo(LocalTime.of(12, 0));
    }

    @Test
    void courseCycleWithUnknownCourseSubjectFailsWithCourseSubjectNotFound() {
        when(cycleRepository.findById(CYCLE_ID)).thenReturn(Optional.of(courseCycle));
        when(courseSubjectRepository.findById(3L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createSection(CYCLE_ID, request("B", null, 3L, 18, null)))
                .isInstanceOf(CourseSubjectNotFoundException.class);

        verifyNoInteractions(courseSectionRepository);
    }

    @Test
    void courseCycleSlotInAClassroomTooSmallIsRejected() {
        when(cycleRepository.findById(CYCLE_ID)).thenReturn(Optional.of(courseCycle));
        when(courseSubjectRepository.findById(3L)).thenReturn(Optional.of(new CourseSubject()));
        when(classroomRepository.findById(CLASSROOM_ID)).thenReturn(Optional.of(classroom(17)));
        persistCourseSections();

        assertThatThrownBy(() -> service.createSection(CYCLE_ID,
                request("B", null, 3L, 18, List.of(slot(DayOfWeek.FRIDAY)))))
                .isInstanceOf(SectionCapacityExceedsClassroomException.class);

        verify(slotRepository, never()).saveAndFlush(any());
    }

    @Test
    void courseCycleSlotWithUnknownClassroomFailsWithClassroomNotFound() {
        when(cycleRepository.findById(CYCLE_ID)).thenReturn(Optional.of(courseCycle));
        when(courseSubjectRepository.findById(3L)).thenReturn(Optional.of(new CourseSubject()));
        when(classroomRepository.findById(CLASSROOM_ID)).thenReturn(Optional.empty());
        persistCourseSections();

        assertThatThrownBy(() -> service.createSection(CYCLE_ID,
                request("B", null, 3L, 18, List.of(slot(DayOfWeek.FRIDAY)))))
                .isInstanceOf(ClassroomNotFoundException.class);
    }

    @Test
    void rejectedCycleStillAcceptsNewSections() {
        programCycle.setStatus(AcademicOfferingCycleStatus.REJECTED);
        when(cycleRepository.findById(CYCLE_ID)).thenReturn(Optional.of(programCycle));
        when(subjectRepository.findById(1L)).thenReturn(Optional.of(subject(SubjectStatus.ACTIVE)));
        persistSubjectSections();

        assertThat(service.createSection(CYCLE_ID, request("A", 1L, null, 10, null))).isEqualTo(100L);
    }

    @Test
    void sectionWithoutShiftIsRejectedBeforeAnythingIsSaved() {
        when(cycleRepository.findById(CYCLE_ID)).thenReturn(Optional.of(programCycle));
        doThrow(new SectionShiftRequiredException()).when(identityAssigner).requireShift(null);

        assertThatThrownBy(() -> service.createSection(CYCLE_ID,
                new CreateCycleSectionRequest("A", 1L, null, 10, null, null, null, null)))
                .isInstanceOf(SectionShiftRequiredException.class);

        verifyNoInteractions(subjectSectionRepository, courseSectionRepository);
    }

    @Test
    void programSectionIsIdentifiedWithTheRequestedShiftAndDescription() {
        when(cycleRepository.findById(CYCLE_ID)).thenReturn(Optional.of(programCycle));
        when(subjectRepository.findById(1L)).thenReturn(Optional.of(subject(SubjectStatus.ACTIVE)));
        persistSubjectSections();

        service.createSection(CYCLE_ID, new CreateCycleSectionRequest("A", 1L, null, 10, null, null, SectionShift.EVENING, "Grupo reducido"));

        verify(identityAssigner).identifyNewSubjectSection(any(SubjectSection.class), eq(SectionShift.EVENING), eq("Grupo reducido"));
    }

    @Test
    void courseSectionIsIdentifiedWithTheRequestedShift() {
        when(cycleRepository.findById(CYCLE_ID)).thenReturn(Optional.of(courseCycle));
        when(courseSubjectRepository.findById(3L)).thenReturn(Optional.of(new CourseSubject()));
        persistCourseSections();

        service.createSection(CYCLE_ID, new CreateCycleSectionRequest("B", null, 3L, 10, null, null, SectionShift.AFTERNOON, null));

        verify(identityAssigner).identifyNewCourseSection(any(CourseSubjectSection.class), eq(SectionShift.AFTERNOON), isNull());
    }

    @Test
    void slotOutsideTheShiftStopsTheCreationBeforeCheckingTheClassroom() {
        when(cycleRepository.findById(CYCLE_ID)).thenReturn(Optional.of(programCycle));
        when(subjectRepository.findById(1L)).thenReturn(Optional.of(subject(SubjectStatus.ACTIVE)));
        persistSubjectSections();
        doAnswer(call -> {
            ((SubjectSection) call.getArgument(0)).setShift(call.getArgument(1));
            return null;
        }).when(identityAssigner).identifyNewSubjectSection(any(SubjectSection.class), any(), any());
        doThrow(new SlotOutsideShiftException(SectionShift.MORNING, LocalTime.of(8, 0), LocalTime.of(12, 0), LocalTime.of(9, 0), LocalTime.of(12, 30)))
                .when(shiftSlotGuard).ensureInsideShift(eq(SectionShift.MORNING), any(), any());

        assertThatThrownBy(() -> service.createSection(CYCLE_ID, request("A", 1L, null, 10, List.of(slot(DayOfWeek.MONDAY)))))
                .isInstanceOf(SlotOutsideShiftException.class);

        verify(conflictChecker, never()).checkClassroomAvailability(any(), any(), any(), any(), any());
        verify(slotRepository, never()).saveAndFlush(any());
    }

    private static CreateCycleSectionRequest request(String name, Long subjectId, Long courseSubjectId, Integer capacity,
                                                     List<ScheduleSlotRequest> slots, Percentage... maxAbsence) {
        return new CreateCycleSectionRequest(name, subjectId, courseSubjectId, capacity, slots,
                maxAbsence.length == 0 ? null : maxAbsence[0], SectionShift.MORNING, null);
    }

    private TermPeriodView period() {
        return new TermPeriodView(term.getId(), term.getStartDate(), term.getEndDate());
    }
}
