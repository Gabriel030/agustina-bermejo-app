package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.domain.AttendanceRegime;
import com.red_escuela.backend.academicstructure.domain.ProgramNotFoundException;
import com.red_escuela.backend.academicstructure.dto.AttendanceRegimeResponse;
import com.red_escuela.backend.academicstructure.exception.ClassHourMinutesRequiredException;
import com.red_escuela.backend.academicstructure.exception.InvalidClassHourMinutesException;
import com.red_escuela.backend.academicstructure.repository.ProgramRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProgramAttendanceRegimeEditor {

    private static final int MIN_MINUTES = 1;
    private static final int MAX_MINUTES = 240;

    private final ProgramRepository programRepository;

    public ProgramAttendanceRegimeEditor(ProgramRepository programRepository) {
        this.programRepository = programRepository;
    }

    @Transactional(readOnly = true)
    public AttendanceRegimeResponse read(Long programId) {
        return programRepository.findById(programId)
                .map(AttendanceRegimeResponse::from)
                .orElseThrow(() -> new ProgramNotFoundException(programId));
    }

    @Transactional
    public AttendanceRegimeResponse change(Long programId, AttendanceRegime regime, Integer classHourMinutes) {
        var program = programRepository.findById(programId)
                .orElseThrow(() -> new ProgramNotFoundException(programId));
        requireValid(regime, classHourMinutes);
        program.changeAttendanceRegime(regime, classHourMinutes);
        return AttendanceRegimeResponse.from(programRepository.save(program));
    }

    private void requireValid(AttendanceRegime regime, Integer classHourMinutes) {
        if (classHourMinutes != null && (classHourMinutes < MIN_MINUTES || classHourMinutes > MAX_MINUTES)) {
            throw new InvalidClassHourMinutesException(MIN_MINUTES, MAX_MINUTES);
        }
        if (regime == AttendanceRegime.PER_HOUR && classHourMinutes == null) {
            throw new ClassHourMinutesRequiredException();
        }
    }
}
