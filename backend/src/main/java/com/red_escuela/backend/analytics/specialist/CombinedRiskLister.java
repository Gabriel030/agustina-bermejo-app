package com.red_escuela.backend.analytics.specialist;

import com.red_escuela.backend.analytics.dto.CombinedRiskItemResponse;
import com.red_escuela.backend.analytics.dto.CombinedRiskResponse;
import com.red_escuela.backend.analytics.dto.CombinedRiskSignal;
import com.red_escuela.backend.attendance.api.AttendanceRiskStudentFinder;
import com.red_escuela.backend.billing.api.StudentOverdueDebtQuery;
import com.red_escuela.backend.enrollment.api.StudentAcademicSignalsReader;
import com.red_escuela.backend.enrollment.api.StudentAcademicSignalsView;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class CombinedRiskLister {

    static final int MINIMUM_SIGNALS = 2;
    static final long FAILED_SUBJECTS_THRESHOLD = 1;
    static final long MINIMUM_STUDENTS_FOR_CONCLUSIONS = 10;
    static final int MAX_PAGE_SIZE = 100;

    private final StudentAcademicSignalsReader studentAcademicSignalsReader;
    private final AttendanceRiskStudentFinder attendanceRiskStudentFinder;
    private final StudentOverdueDebtQuery studentOverdueDebtQuery;
    private final CurrentBillingModePort currentBillingModePort;
    private final Clock clock;

    public CombinedRiskLister(StudentAcademicSignalsReader studentAcademicSignalsReader,
                              AttendanceRiskStudentFinder attendanceRiskStudentFinder,
                              StudentOverdueDebtQuery studentOverdueDebtQuery,
                              CurrentBillingModePort currentBillingModePort, Clock clock) {
        this.studentAcademicSignalsReader = studentAcademicSignalsReader;
        this.attendanceRiskStudentFinder = attendanceRiskStudentFinder;
        this.studentOverdueDebtQuery = studentOverdueDebtQuery;
        this.currentBillingModePort = currentBillingModePort;
        this.clock = clock;
    }

    public CombinedRiskResponse list(Long programId, Long termId, int page, int size) {
        int boundedPage = Math.max(page, 0);
        int boundedSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        boolean overdueSignalEvaluated = currentBillingModePort.currentMode() == BillingMode.FULL;
        LocalDateTime now = LocalDateTime.now(clock);
        Long resolvedTermId = studentAcademicSignalsReader.resolveTermId(termId, now);
        if (resolvedTermId == null) {
            return new CombinedRiskResponse(List.of(), 0, boundedPage, boundedSize, overdueSignalEvaluated, false, true);
        }
        List<StudentAcademicSignalsView> students = studentAcademicSignalsReader.readSignals(programId, resolvedTermId, now);
        Set<Long> attendanceRisk = attendanceRiskStudentFinder.findStudentIdsAtRisk(programId, resolvedTermId);
        Map<Long, Boolean> overdueByStudent = new HashMap<>();
        List<Candidate> atRisk = new ArrayList<>();
        for (StudentAcademicSignalsView student : students) {
            List<CombinedRiskSignal> signals = signalsOf(student, attendanceRisk, overdueSignalEvaluated, overdueByStudent);
            if (signals.size() >= MINIMUM_SIGNALS) {
                atRisk.add(new Candidate(student, signals));
            }
        }
        atRisk.sort((left, right) -> Integer.compare(right.signals().size(), left.signals().size()));
        List<CombinedRiskItemResponse> items = atRisk.stream()
                .skip((long) boundedPage * boundedSize)
                .limit(boundedSize)
                .map(CombinedRiskLister::toItem)
                .toList();
        boolean includesImportedData = students.stream().anyMatch(StudentAcademicSignalsView::imported);
        return new CombinedRiskResponse(items, atRisk.size(), boundedPage, boundedSize, overdueSignalEvaluated, includesImportedData,
                students.size() < MINIMUM_STUDENTS_FOR_CONCLUSIONS);
    }

    private List<CombinedRiskSignal> signalsOf(StudentAcademicSignalsView student, Set<Long> attendanceRisk,
                                               boolean overdueSignalEvaluated, Map<Long, Boolean> overdueByStudent) {
        List<CombinedRiskSignal> signals = new ArrayList<>();
        if (attendanceRisk.contains(student.studentId())) {
            signals.add(CombinedRiskSignal.ATTENDANCE);
        }
        if (student.failedSubjects() >= FAILED_SUBJECTS_THRESHOLD) {
            signals.add(CombinedRiskSignal.FAILED_SUBJECTS);
        }
        if (student.noActivity()) {
            signals.add(CombinedRiskSignal.NO_ACTIVITY);
        }
        if (overdueSignalEvaluated && !signals.isEmpty()
                && overdueByStudent.computeIfAbsent(student.studentId(), studentOverdueDebtQuery::hasOverdueDebt)) {
            signals.add(CombinedRiskSignal.OVERDUE_DEBT);
        }
        return signals;
    }

    private static CombinedRiskItemResponse toItem(Candidate candidate) {
        StudentAcademicSignalsView student = candidate.student();
        return new CombinedRiskItemResponse(student.studentId(), student.firstName(), student.lastName(), student.documentNumber(),
                student.programId(), student.programName(), candidate.signals());
    }

    private record Candidate(StudentAcademicSignalsView student, List<CombinedRiskSignal> signals) {
    }
}
