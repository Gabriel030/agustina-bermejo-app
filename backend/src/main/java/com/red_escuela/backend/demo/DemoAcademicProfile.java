package com.red_escuela.backend.demo;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public enum DemoAcademicProfile {
    EXCELLENT(List.of(8, 9, 8, 9), 0, null, 0, List.of(8, 9)),
    REGULAR(List.of(5, 6, 5, 6), 1, null, 0, List.of(6, 6)),
    FAILING(List.of(2, 3, 2, 3), 3, null, 0, List.of(8, 2)),
    PENDING(List.of(7), 2, null, 0, List.of(7, 7)),
    RECOVERED(List.of(3, 8, 8, 8), 1, 0, 7, List.of(7, 8));

    private final List<Integer> examScores;
    private final int absences;
    private final Integer recoveredExamIndex;
    private final int recoveryScore;
    private final List<Integer> courseworkScores;

    DemoAcademicProfile(List<Integer> examScores, int absences, Integer recoveredExamIndex, int recoveryScore,
                         List<Integer> courseworkScores) {
        this.examScores = examScores;
        this.absences = absences;
        this.recoveredExamIndex = recoveredExamIndex;
        this.recoveryScore = recoveryScore;
        this.courseworkScores = courseworkScores;
    }

    public static DemoAcademicProfile of(long sectionEnrollmentId) {
        return values()[(int) (sectionEnrollmentId % values().length)];
    }

    public List<BigDecimal> examScores() {
        return examScores(examScores.size());
    }

    public List<BigDecimal> examScores(int examCount) {
        return examScores.subList(0, Math.min(examCount, examScores.size())).stream().map(BigDecimal::valueOf).toList();
    }

    public List<BigDecimal> courseworkScores(int courseworkCount) {
        return courseworkScores.subList(0, Math.min(courseworkCount, courseworkScores.size())).stream().map(BigDecimal::valueOf).toList();
    }

    public boolean mayTakeExams(int courseworkCount, BigDecimal minRegularGrade) {
        List<BigDecimal> scores = courseworkScores(courseworkCount);
        return scores.size() == courseworkCount && scores.stream().allMatch(score -> score.compareTo(minRegularGrade) >= 0);
    }

    public List<BigDecimal> expectedExamScores(int examCount, int courseworkCount, BigDecimal minRegularGrade) {
        return mayTakeExams(courseworkCount, minRegularGrade) ? scoresAfterRecovery(examCount) : List.of();
    }

    public List<BigDecimal> scoresAfterRecovery(int examCount) {
        List<BigDecimal> scores = new ArrayList<>(examScores(examCount));
        if (recoveredExamIndex != null && recoveredExamIndex < scores.size()) {
            scores.set(recoveredExamIndex, BigDecimal.valueOf(recoveryScore));
        }
        return scores;
    }

    public Integer recoveredExamIndex() {
        return recoveredExamIndex;
    }

    public BigDecimal recoveryScore() {
        return BigDecimal.valueOf(recoveryScore);
    }

    public int absences() {
        return absences;
    }
}
