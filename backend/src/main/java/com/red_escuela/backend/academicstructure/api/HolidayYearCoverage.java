package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.academicstructure.repository.HolidayRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Component
@Transactional(readOnly = true)
public class HolidayYearCoverage {

    public static final int MINIMUM_HOLIDAYS_PER_YEAR = 5;

    private final HolidayRepository holidayRepository;

    public HolidayYearCoverage(HolidayRepository holidayRepository) {
        this.holidayRepository = holidayRepository;
    }

    public boolean hasMinimumHolidays(int year) {
        long loaded = holidayRepository.countByDateBetween(LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));
        return loaded >= MINIMUM_HOLIDAYS_PER_YEAR;
    }
}
