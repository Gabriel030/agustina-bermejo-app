package com.red_escuela.backend.academicrecord.usecase;

import com.red_escuela.backend.academicrecord.dto.CalendarOwner;
import com.red_escuela.backend.academicrecord.dto.MyCalendarResponse;

import java.time.LocalDate;

public interface ReadMyCalendarUseCase {

    MyCalendarResponse read(CalendarOwner owner, LocalDate from, LocalDate to);

    MyCalendarResponse readEmpty(LocalDate from, LocalDate to);
}
