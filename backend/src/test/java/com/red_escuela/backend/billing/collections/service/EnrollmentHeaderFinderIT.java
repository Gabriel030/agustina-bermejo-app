package com.red_escuela.backend.billing.collections.service;

import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.repository.ProgramRepository;
import com.red_escuela.backend.enrollment.api.EnrollmentHeader;
import com.red_escuela.backend.enrollment.api.EnrollmentHeaderFinder;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class EnrollmentHeaderFinderIT extends AbstractLateFeeScenarioIT {
    private static final long MISSING_ID = Long.MAX_VALUE;

    @Autowired
    private EnrollmentHeaderFinder finder;
    @Autowired
    private ProgramRepository programRepository;
    @Autowired
    private ProgramEnrollmentRepository programEnrollmentRepository;

    @Test
    void describesACourseEnrollmentWithTheStudentAndTheCourseData() {
        arrange(2044);

        EnrollmentHeader header = finder.findCourseEnrollmentHeader(enrollment.getId()).orElseThrow();

        assertThat(header.enrollmentId()).isEqualTo(enrollment.getId());
        assertThat(header.studentId()).isEqualTo(student.getId());
        assertThat(header.studentDni()).isEqualTo(person.getDni());
        assertThat(header.offeringId()).isEqualTo(enrollment.getCourse().getId());
        assertThat(header.offeringName()).isEqualTo(enrollment.getCourse().getName());
        assertThat(finder.findCourseEnrollmentHeadersByStudentId(student.getId())).containsExactly(header);
    }

    @Test
    void describesAProgramEnrollmentWithTheStudentAndTheProgramData() {
        arrange(2045);
        ProgramEnrollment programEnrollment = persistProgramEnrollment();

        EnrollmentHeader header = finder.findProgramEnrollmentHeader(programEnrollment.getId()).orElseThrow();

        assertThat(header.studentId()).isEqualTo(student.getId());
        assertThat(header.studentDni()).isEqualTo(person.getDni());
        assertThat(header.offeringId()).isEqualTo(programEnrollment.getProgram().getId());
        assertThat(header.offeringName()).isEqualTo(programEnrollment.getProgram().getName());
        assertThat(finder.findProgramEnrollmentHeadersByStudentId(student.getId())).containsExactly(header);
    }

    @Test
    void returnsNothingForMissingEnrollmentsAndOtherStudents() {
        arrange(2046);

        assertThat(finder.findCourseEnrollmentHeader(MISSING_ID)).isEmpty();
        assertThat(finder.findProgramEnrollmentHeader(MISSING_ID)).isEmpty();
        assertThat(finder.findCourseEnrollmentHeadersById(List.of())).isEmpty();
        assertThat(finder.findCourseEnrollmentHeadersByStudentId(persistAnotherStudent().getId())).isEmpty();
    }

    private ProgramEnrollment persistProgramEnrollment() {
        Program program = new Program();
        program.setName("Carrera de cabecera " + System.nanoTime());
        program.setTotalYears(3);
        program.setTotalCreditsRequired(0);
        ProgramEnrollment created = new ProgramEnrollment();
        created.setStudent(student);
        created.setProgram(programRepository.save(program));
        created.setStatus(ProgramEnrollmentStatus.ENROLLED);
        created.setEnrollmentDate(LocalDateTime.of(2045, 3, 1, 10, 0));
        return programEnrollmentRepository.save(created);
    }
}
