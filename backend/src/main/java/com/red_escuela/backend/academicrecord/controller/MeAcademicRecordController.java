package com.red_escuela.backend.academicrecord.controller;

import com.red_escuela.backend.academicrecord.dto.MyScheduleResponse;
import com.red_escuela.backend.academicrecord.dto.StudentAttendanceResponse;
import com.red_escuela.backend.academicrecord.dto.StudentAttendanceRiskResponse;
import com.red_escuela.backend.academicrecord.dto.StudentEvaluationDatesResponse;
import com.red_escuela.backend.academicrecord.dto.StudentGradeItemResponse;
import com.red_escuela.backend.academicrecord.dto.StudentGradeProjectionResponse;
import com.red_escuela.backend.academicrecord.usecase.ListMyActiveSectionSchedulesUseCase;
import com.red_escuela.backend.academicrecord.usecase.ListMyEnrollmentEvaluationDatesUseCase;
import com.red_escuela.backend.academicrecord.usecase.ListMyEnrollmentGradeItemsUseCase;
import com.red_escuela.backend.academicrecord.usecase.ListMyEnrollmentAttendanceUseCase;
import com.red_escuela.backend.academicrecord.usecase.ReadMyEnrollmentAttendanceRiskUseCase;
import com.red_escuela.backend.academicrecord.usecase.ReadMyEnrollmentGradeProjectionUseCase;
import com.red_escuela.backend.academicrecord.usecase.SubmitMyAbsenceProofUseCase;
import com.red_escuela.backend.identity.specialist.CurrentStudentService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/me")
public class MeAcademicRecordController {
    private final CurrentStudentService currentStudentService;
    private final ListMyEnrollmentGradeItemsUseCase listMyEnrollmentGradeItemsUseCase;
    private final ListMyEnrollmentEvaluationDatesUseCase listMyEnrollmentEvaluationDatesUseCase;
    private final ListMyEnrollmentAttendanceUseCase listMyEnrollmentAttendanceUseCase;
    private final ReadMyEnrollmentAttendanceRiskUseCase readMyEnrollmentAttendanceRiskUseCase;
    private final SubmitMyAbsenceProofUseCase submitMyAbsenceProofUseCase;
    private final ListMyActiveSectionSchedulesUseCase listMyActiveSectionSchedulesUseCase;
    private final ReadMyEnrollmentGradeProjectionUseCase readMyEnrollmentGradeProjectionUseCase;

    public MeAcademicRecordController(
            CurrentStudentService currentStudentService,
            ListMyEnrollmentGradeItemsUseCase listMyEnrollmentGradeItemsUseCase,
            ListMyEnrollmentEvaluationDatesUseCase listMyEnrollmentEvaluationDatesUseCase,
            ListMyEnrollmentAttendanceUseCase listMyEnrollmentAttendanceUseCase,
            ReadMyEnrollmentAttendanceRiskUseCase readMyEnrollmentAttendanceRiskUseCase,
            SubmitMyAbsenceProofUseCase submitMyAbsenceProofUseCase,
            ListMyActiveSectionSchedulesUseCase listMyActiveSectionSchedulesUseCase,
            ReadMyEnrollmentGradeProjectionUseCase readMyEnrollmentGradeProjectionUseCase) {
        this.currentStudentService = currentStudentService;
        this.listMyEnrollmentGradeItemsUseCase = listMyEnrollmentGradeItemsUseCase;
        this.listMyEnrollmentEvaluationDatesUseCase = listMyEnrollmentEvaluationDatesUseCase;
        this.listMyEnrollmentAttendanceUseCase = listMyEnrollmentAttendanceUseCase;
        this.readMyEnrollmentAttendanceRiskUseCase = readMyEnrollmentAttendanceRiskUseCase;
        this.submitMyAbsenceProofUseCase = submitMyAbsenceProofUseCase;
        this.listMyActiveSectionSchedulesUseCase = listMyActiveSectionSchedulesUseCase;
        this.readMyEnrollmentGradeProjectionUseCase = readMyEnrollmentGradeProjectionUseCase;
    }

    @GetMapping("/schedule")
    public MyScheduleResponse mySchedule() {
        return currentStudentService.findCurrentStudent()
                .map(student -> listMyActiveSectionSchedulesUseCase.list(student.getId()))
                .orElseGet(listMyActiveSectionSchedulesUseCase::listEmpty);
    }

    @GetMapping("/section-enrollments/{id}/attendance")
    public List<StudentAttendanceResponse> myAttendance(@PathVariable Long id) {
        return listMyEnrollmentAttendanceUseCase.list(currentStudentService.resolveCurrentStudent().getId(), id);
    }

    @GetMapping("/section-enrollments/{id}/attendance/risk")
    public StudentAttendanceRiskResponse myAttendanceRisk(@PathVariable Long id) {
        return readMyEnrollmentAttendanceRiskUseCase.read(currentStudentService.resolveCurrentStudent().getId(), id);
    }

    @GetMapping("/section-enrollments/{id}/grade-items")
    public List<StudentGradeItemResponse> myGrades(@PathVariable Long id) {
        return listMyEnrollmentGradeItemsUseCase.list(currentStudentService.resolveCurrentStudent().getId(), id);
    }

    @GetMapping("/section-enrollments/{id}/grade-projection")
    public StudentGradeProjectionResponse myGradeProjection(@PathVariable Long id) {
        return readMyEnrollmentGradeProjectionUseCase.readMyEnrollmentGradeProjection(
                currentStudentService.resolveCurrentStudent().getId(), id);
    }

    @GetMapping("/section-enrollments/{id}/evaluation-dates")
    public StudentEvaluationDatesResponse myEvaluationDates(@PathVariable Long id) {
        return listMyEnrollmentEvaluationDatesUseCase.list(currentStudentService.resolveCurrentStudent().getId(), id);
    }

    @PostMapping(value = "/attendance/{id}/justify", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public StudentAttendanceResponse justifyMyAbsence(
            @PathVariable Long id, @RequestParam(required = false) String reason, @RequestPart MultipartFile comprobante) {
        return submitMyAbsenceProofUseCase.submit(
                currentStudentService.resolveCurrentStudent().getId(), id, reason, comprobante);
    }
}
