package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.api.TermPeriodView;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycle;
import com.red_escuela.backend.academicstructure.entity.CourseEditionPeriod;
import com.red_escuela.backend.academicstructure.entity.CourseSubjectSection;
import com.red_escuela.backend.academicstructure.entity.SectionScheduleSlot;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.academicstructure.repository.SectionScheduleSlotRepository;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

final class SchedulePeriods {

    private SchedulePeriods() {
    }

    static TermPeriodView of(Term term) {
        return new TermPeriodView(term.getId(), term.getStartDate(), term.getEndDate());
    }

    static TermPeriodView of(SubjectSection section) {
        return of(section.getTerm());
    }

    static TermPeriodView of(CourseSubjectSection section) {
        Long sharedTermId = section.hasOwnPeriod() ? null : section.getTerm().getId();
        return new TermPeriodView(sharedTermId, section.periodStart(), section.periodEnd());
    }

    static TermPeriodView of(AcademicOfferingCycle cycle) {
        return of(cycle.getTerm(), cycle.getCoursePeriod());
    }

    static TermPeriodView of(Term term, CourseEditionPeriod editionPeriod) {
        if (editionPeriod == null || (editionPeriod.getStartDate() == null && editionPeriod.getEndDate() == null)) {
            return of(term);
        }
        return new TermPeriodView(null,
                editionPeriod.getStartDate() != null ? editionPeriod.getStartDate().atStartOfDay() : term.getStartDate(),
                editionPeriod.getEndDate() != null ? editionPeriod.getEndDate().atTime(LocalTime.of(23, 59, 59)) : term.getEndDate());
    }

    static List<SectionScheduleSlot> findOccupyingSlots(SectionScheduleSlotRepository slotRepository, TermPeriodView period,
                                                        DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime) {
        return slotRepository.findOccupyingSlots(period.termId(), period.startDate(), period.endDate(),
                period.startDate().toLocalDate(), period.endDate().toLocalDate(), dayOfWeek, startTime, endTime);
    }

    static List<SectionScheduleSlot> findInstructorOccupyingSlots(SectionScheduleSlotRepository slotRepository,
                                                                  Long instructorId, TermPeriodView period,
                                                                  DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime) {
        return slotRepository.findInstructorOccupyingSlots(instructorId, period.termId(), period.startDate(), period.endDate(),
                period.startDate().toLocalDate(), period.endDate().toLocalDate(), dayOfWeek, startTime, endTime);
    }
}
