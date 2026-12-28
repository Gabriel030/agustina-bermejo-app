package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.testsupport.TermFixtures;
import com.red_escuela.backend.academicstructure.api.SectionScheduleFinder;
import com.red_escuela.backend.academicstructure.api.SectionSlotView;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.evaluation.dto.CreateExamBoardRequest;
import com.red_escuela.backend.evaluation.dto.ExamBoardSettingsResponse;
import com.red_escuela.backend.evaluation.entity.ExamBoardDefaultPresidentMode;
import com.red_escuela.backend.evaluation.entity.SectionEvaluationConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SectionFinalCallCreatorTest {

    private static final LocalDateTime APPROVED_AT = LocalDateTime.of(2026, 10, 1, 9, 0);
    private static final LocalDate TUESDAY = LocalDate.of(2026, 12, 1);

    @Mock
    private ExamBoardManager examBoardService;
    @Mock
    private SectionScheduleFinder sectionScheduleFinder;
    @Mock
    private ExamBoardSettingsEditor settingsEditor;

    private SectionFinalCallCreator creator;
    private SubjectSection section;

    @BeforeEach
    void setUp() {
        lenient().when(settingsEditor.read()).thenReturn(
                new ExamBoardSettingsResponse(2, ExamBoardDefaultPresidentMode.NONE));
        creator = new SectionFinalCallCreator(examBoardService, sectionScheduleFinder, settingsEditor);
        Subject subject = new Subject();
        subject.setId(11L);
        Term term = TermFixtures.newTerm();
        term.setId(22L);
        section = new SubjectSection();
        section.setId(33L);
        section.setSubject(subject);
        section.setTerm(term);
    }

    @Test
    void usesTheSlotOfTheExamWeekdayForTheTimeAndClassroom() {
        when(sectionScheduleFinder.findProgramSectionSlots(33L)).thenReturn(List.of(
                new SectionSlotView(DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.of(10, 0), "Aula 1"),
                new SectionSlotView(DayOfWeek.TUESDAY, LocalTime.of(18, 0), LocalTime.of(20, 0), "Aula 2")));

        creator.createFinalCalls(config(TUESDAY, null));

        CreateExamBoardRequest request = capturedRequest(1);
        assertThat(request.examDate()).isEqualTo(TUESDAY.atTime(18, 0));
        assertThat(request.classroom()).isEqualTo("Aula 2");
        assertThat(request.subjectId()).isEqualTo(11L);
        assertThat(request.termId()).isEqualTo(22L);
        assertThat(request.registrationEnd()).isEqualTo(TUESDAY.minusDays(2).atTime(23, 59));
    }

    @Test
    void closesRegistrationTheConfiguredNumberOfDaysBeforeTheExam() {
        when(settingsEditor.read()).thenReturn(new ExamBoardSettingsResponse(5, ExamBoardDefaultPresidentMode.NONE));
        when(sectionScheduleFinder.findProgramSectionSlots(33L)).thenReturn(List.of(
                new SectionSlotView(DayOfWeek.TUESDAY, LocalTime.of(18, 0), LocalTime.of(20, 0), "Aula 2")));

        creator.createFinalCalls(config(TUESDAY, null));

        assertThat(capturedRequest(1).registrationEnd()).isEqualTo(TUESDAY.minusDays(5).atTime(23, 59));
    }

    @Test
    void fallsBackToTheEarliestSlotOfTheWeekWhenNoSlotMatchesTheWeekday() {
        when(sectionScheduleFinder.findProgramSectionSlots(33L)).thenReturn(List.of(
                new SectionSlotView(DayOfWeek.FRIDAY, LocalTime.of(19, 0), LocalTime.of(21, 0), "Aula 5"),
                new SectionSlotView(DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.of(10, 0), "Aula 1")));

        creator.createFinalCalls(config(TUESDAY, null));

        CreateExamBoardRequest request = capturedRequest(1);
        assertThat(request.examDate()).isEqualTo(TUESDAY.atTime(8, 0));
        assertThat(request.classroom()).isEqualTo("Aula 1");
    }

    @Test
    void usesTheStartOfTheDayWithoutClassroomWhenTheSectionHasNoSlots() {
        when(sectionScheduleFinder.findProgramSectionSlots(33L)).thenReturn(List.of());

        creator.createFinalCalls(config(TUESDAY, TUESDAY.plusDays(7)));

        List<CreateExamBoardRequest> requests = capturedRequests(2);
        assertThat(requests.get(0).examDate()).isEqualTo(TUESDAY.atStartOfDay());
        assertThat(requests.get(0).classroom()).isNull();
        assertThat(requests.get(1).examDate()).isEqualTo(TUESDAY.plusDays(7).atStartOfDay());
    }

    @Test
    void approvingLessThanTwoDaysBeforeTheExamKeepsTheWindowOrdered() {
        when(sectionScheduleFinder.findProgramSectionSlots(33L)).thenReturn(List.of());
        LocalDateTime lateApproval = TUESDAY.minusDays(1).atTime(10, 0);

        creator.createFinalCalls(config(TUESDAY, null, lateApproval));

        CreateExamBoardRequest request = capturedRequest(1);
        assertThat(request.registrationStart()).isEqualTo(lateApproval);
        assertThat(request.registrationEnd()).isEqualTo(TUESDAY.atStartOfDay());
        assertThat(request.registrationStart()).isBeforeOrEqualTo(request.registrationEnd());
    }

    @Test
    void approvingAfterTheExamClampsTheWindowToTheExamDate() {
        when(sectionScheduleFinder.findProgramSectionSlots(33L)).thenReturn(List.of());

        creator.createFinalCalls(config(TUESDAY, null, TUESDAY.plusDays(3).atTime(10, 0)));

        CreateExamBoardRequest request = capturedRequest(1);
        assertThat(request.registrationStart()).isEqualTo(TUESDAY.atStartOfDay());
        assertThat(request.registrationEnd()).isEqualTo(TUESDAY.atStartOfDay());
    }

    @Test
    void createsNoExamBoardForAMissingCallDate() {
        when(sectionScheduleFinder.findProgramSectionSlots(33L)).thenReturn(List.of());

        creator.createFinalCalls(config(null, null));

        verify(examBoardService, never()).createWithDefaultPresident(any());
    }

    private SectionEvaluationConfig config(LocalDate firstCall, LocalDate secondCall) {
        return config(firstCall, secondCall, APPROVED_AT);
    }

    private SectionEvaluationConfig config(LocalDate firstCall, LocalDate secondCall, LocalDateTime approvedAt) {
        SectionEvaluationConfig config = new SectionEvaluationConfig();
        config.setSubjectSection(section);
        config.setFinalCall1Date(firstCall);
        config.setFinalCall2Date(secondCall);
        config.setReviewedAt(approvedAt);
        return config;
    }

    private CreateExamBoardRequest capturedRequest(int expectedCount) {
        return capturedRequests(expectedCount).get(0);
    }

    private List<CreateExamBoardRequest> capturedRequests(int expectedCount) {
        ArgumentCaptor<CreateExamBoardRequest> captor = ArgumentCaptor.forClass(CreateExamBoardRequest.class);
        verify(examBoardService, times(expectedCount)).createWithDefaultPresident(captor.capture());
        return captor.getAllValues();
    }
}
