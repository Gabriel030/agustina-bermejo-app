package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.api.SectionScheduleFinder;
import com.red_escuela.backend.academicstructure.api.SectionSlotView;
import com.red_escuela.backend.evaluation.domain.SectionRef;
import com.red_escuela.backend.evaluation.dto.CreateExamBoardRequest;
import com.red_escuela.backend.evaluation.entity.SectionEvaluationConfig;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
public class SectionFinalCallCreator {

    private static final LocalTime REGISTRATION_CLOSING_TIME = LocalTime.of(23, 59);

    private final ExamBoardManager examBoardService;
    private final SectionScheduleFinder sectionScheduleFinder;
    private final ExamBoardSettingsEditor settingsEditor;

    public SectionFinalCallCreator(ExamBoardManager examBoardService, SectionScheduleFinder sectionScheduleFinder,
                                   ExamBoardSettingsEditor settingsEditor) {
        this.examBoardService = examBoardService;
        this.sectionScheduleFinder = sectionScheduleFinder;
        this.settingsEditor = settingsEditor;
    }

    public void createFinalCalls(SectionEvaluationConfig config) {
        SectionRef section = SectionEvaluationConfigOwner.sectionRefOf(config);
        List<SectionSlotView> slots = section.isCourse()
                ? sectionScheduleFinder.findCourseSectionSlots(section.id())
                : sectionScheduleFinder.findProgramSectionSlots(section.id());
        int registrationClosesDaysBefore = settingsEditor.read().registrationClosesDaysBefore();
        createFinalCall(config, slots, config.getFinalCall1Date(), config.getReviewedAt(), registrationClosesDaysBefore);
        createFinalCall(config, slots, config.getFinalCall2Date(), config.getReviewedAt(), registrationClosesDaysBefore);
    }

    private void createFinalCall(SectionEvaluationConfig config, List<SectionSlotView> slots, LocalDate examDay,
                                 LocalDateTime approvedAt, int registrationClosesDaysBefore) {
        if (examDay == null) {
            return;
        }
        Optional<SectionSlotView> slot = slotFor(slots, examDay);
        LocalDateTime examDate = slot.map(s -> examDay.atTime(s.startTime())).orElse(examDay.atStartOfDay());
        String classroom = slot.map(SectionSlotView::classroomName).orElse(null);
        LocalDateTime registrationEnd = examDay.minusDays(registrationClosesDaysBefore).atTime(REGISTRATION_CLOSING_TIME);
        LocalDateTime registrationStart = approvedAt;
        if (registrationStart != null && registrationStart.isAfter(registrationEnd)) {
            registrationEnd = examDate;
            if (registrationStart.isAfter(examDate)) {
                registrationStart = examDate;
            }
        }
        examBoardService.createWithDefaultPresident(new CreateExamBoardRequest(
                config.subjectId(), config.courseSubjectId(), config.term().getId(),
                examDate, registrationStart, registrationEnd, classroom));
    }

    private Optional<SectionSlotView> slotFor(List<SectionSlotView> slots, LocalDate examDay) {
        Comparator<SectionSlotView> byWeekTime = Comparator.comparing(SectionSlotView::dayOfWeek)
                .thenComparing(SectionSlotView::startTime);
        return slots.stream()
                .filter(s -> s.dayOfWeek() == examDay.getDayOfWeek())
                .min(byWeekTime)
                .or(() -> slots.stream().min(byWeekTime));
    }
}
