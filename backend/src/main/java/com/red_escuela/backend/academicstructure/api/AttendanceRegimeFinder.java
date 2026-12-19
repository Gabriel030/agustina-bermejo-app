package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.academicstructure.repository.ProgramRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

@Service
public class AttendanceRegimeFinder {

    private final ProgramRepository programRepository;

    public AttendanceRegimeFinder(ProgramRepository programRepository) {
        this.programRepository = programRepository;
    }

    @Transactional(readOnly = true)
    public Map<Long, Integer> classHourMinutesBySectionId(Collection<Long> sectionIds) {
        Map<Long, Integer> minutes = new HashMap<>();
        if (sectionIds.isEmpty()) {
            return minutes;
        }
        programRepository.findPerHourSections(sectionIds)
                .forEach(row -> minutes.put(row.sectionId(), row.classHourMinutes()));
        return minutes;
    }
}
