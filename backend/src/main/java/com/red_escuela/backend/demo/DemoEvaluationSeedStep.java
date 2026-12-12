package com.red_escuela.backend.demo;

import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
@Profile("demo")
public class DemoEvaluationSeedStep implements DemoSeedStep {
    public static final int STEP_ORDER = 50;

    private static final int FIRST_EXAM_DAYS_AGO = 56;
    private static final int LAST_EXAM_DAYS_AGO = 21;
    private static final int COURSEWORK_LEAD_DAYS = 14;
    private static final int COURSEWORK_SPACING_DAYS = 7;

    private final DemoSeedSession session;
    private final JdbcTemplate jdbcTemplate;

    public DemoEvaluationSeedStep(DemoSeedSession session, JdbcTemplate jdbcTemplate) {
        this.session = session;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public int order() {
        return STEP_ORDER;
    }

    @Override
    public String label() {
        return "notas";
    }

    @Override
    public void seed(DemoDataset dataset) {
        LocalDate today = ApplicationTime.today();
        List<Long> sectionIds = session.enrolledSectionIdsOf(dataset);
        for (long sectionId : sectionIds) {
            gradeSection(sectionId, today);
        }
    }

    private void gradeSection(long sectionId, LocalDate today) {
        JsonNode roster = session.api().get(DemoPersona.TEACHER, "/program-sections/" + sectionId + "/roster");
        if (roster.isEmpty()) {
            throw new IllegalStateException("La comisión " + sectionId + " no tiene alumnos para calificar");
        }
        Map<String, Object> schemeRow = jdbcTemplate.queryForMap("""
                select es.name, es.exam_count_expected, es.min_regular_grade from subject_section ss
                join subject s on s.id = ss.subject_id
                join evaluation_scheme es on es.id = s.evaluation_scheme_id
                where ss.id = ?""", sectionId);
        int examCount = ((Number) schemeRow.get("exam_count_expected")).intValue();
        BigDecimal minRegularGrade = (BigDecimal) schemeRow.get("min_regular_grade");
        DemoEvaluationRegime regime = DemoEvaluationRegime.ofSchemeName((String) schemeRow.get("name"));
        int courseworkCount = regime == null ? 0 : regime.courseworkCount();
        int loadedExams = 0;
        int loadedCoursework = 0;
        Map<Long, Long> recoverableItemIdsByEnrollment = new LinkedHashMap<>();
        Map<Long, DemoAcademicProfile> profilesByEnrollment = new LinkedHashMap<>();
        for (JsonNode entry : roster) {
            long sectionEnrollmentId = entry.get("enrollmentId").asLong();
            DemoAcademicProfile profile = DemoAcademicProfile.of(sectionEnrollmentId);
            List<BigDecimal> courseworkScores = profile.courseworkScores(courseworkCount);
            for (int coursework = 0; coursework < courseworkScores.size(); coursework++) {
                loadGrade("TP", sectionEnrollmentId, coursework + 1, today.minusDays(courseworkDaysAgo(coursework)), courseworkScores.get(coursework));
            }
            loadedCoursework = Math.max(loadedCoursework, courseworkScores.size());
            boolean mayTakeExams = courseworkScores.size() == courseworkCount
                    && courseworkScores.stream().allMatch(score -> score.compareTo(minRegularGrade) >= 0);
            if (!mayTakeExams) {
                continue;
            }
            List<BigDecimal> scores = profile.examScores(examCount);
            for (int exam = 0; exam < scores.size(); exam++) {
                long gradeItemId = loadGrade("EXAM", sectionEnrollmentId, exam + 1, today.minusDays(daysAgo(exam, examCount)), scores.get(exam));
                if (profile.recoveredExamIndex() != null && profile.recoveredExamIndex() == exam) {
                    recoverableItemIdsByEnrollment.put(sectionEnrollmentId, gradeItemId);
                    profilesByEnrollment.put(sectionEnrollmentId, profile);
                }
            }
            loadedExams = Math.max(loadedExams, scores.size());
        }
        for (int coursework = 1; coursework <= loadedCoursework; coursework++) {
            publishGrades(sectionId, "TP", coursework);
        }
        for (int exam = 1; exam <= loadedExams; exam++) {
            publishGrades(sectionId, "EXAM", exam);
        }
        recoverableItemIdsByEnrollment.forEach((enrollmentId, gradeItemId) ->
                recordRecovery(gradeItemId, profilesByEnrollment.get(enrollmentId).recoveryScore()));
    }

    private static int courseworkDaysAgo(int courseworkIndex) {
        return FIRST_EXAM_DAYS_AGO + COURSEWORK_LEAD_DAYS - courseworkIndex * COURSEWORK_SPACING_DAYS;
    }

    private int examCountOf(long sectionId) {
        return jdbcTemplate.queryForObject("""
                select es.exam_count_expected from subject_section ss
                join subject s on s.id = ss.subject_id
                join evaluation_scheme es on es.id = s.evaluation_scheme_id
                where ss.id = ?""", Integer.class, sectionId);
    }

    private static int daysAgo(int examIndex, int examCount) {
        if (examCount == 1) {
            return LAST_EXAM_DAYS_AGO;
        }
        return FIRST_EXAM_DAYS_AGO - Math.round((float) examIndex * (FIRST_EXAM_DAYS_AGO - LAST_EXAM_DAYS_AGO) / (examCount - 1));
    }

    private void recordRecovery(long gradeItemId, BigDecimal score) {
        session.api().post(DemoPersona.TEACHER, "/grade-items/" + gradeItemId + "/recovery", Map.of("score", score));
    }

    private void publishGrades(long sectionId, String gradeType, int sequenceNumber) {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("gradeType", gradeType);
        request.put("sequenceNumber", sequenceNumber);
        session.api().post(DemoPersona.TEACHER, "/program-sections/" + sectionId + "/grade-items/publish", request);
    }

    private long loadGrade(String type, long sectionEnrollmentId, int sequenceNumber, LocalDate date, BigDecimal score) {
        Map<String, Object> gradeItem = new LinkedHashMap<>();
        gradeItem.put("type", type);
        gradeItem.put("sequenceNumber", sequenceNumber);
        gradeItem.put("date", date.atStartOfDay().toString());
        gradeItem.put("score", score);
        return session.api().post(DemoPersona.TEACHER, "/section-enrollments/" + sectionEnrollmentId + "/grade-items", gradeItem).get("id").asLong();
    }
}
