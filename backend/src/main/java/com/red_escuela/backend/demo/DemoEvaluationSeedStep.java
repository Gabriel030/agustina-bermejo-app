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
        int examCount = examCountOf(sectionId);
        int loadedExams = 0;
        Map<Long, Long> recoverableItemIdsByEnrollment = new LinkedHashMap<>();
        Map<Long, DemoAcademicProfile> profilesByEnrollment = new LinkedHashMap<>();
        for (JsonNode entry : roster) {
            long sectionEnrollmentId = entry.get("enrollmentId").asLong();
            DemoAcademicProfile profile = DemoAcademicProfile.of(sectionEnrollmentId);
            List<BigDecimal> scores = profile.examScores(examCount);
            for (int exam = 0; exam < scores.size(); exam++) {
                long gradeItemId = loadExam(sectionEnrollmentId, exam + 1, today.minusDays(daysAgo(exam, examCount)), scores.get(exam));
                if (profile.recoveredExamIndex() != null && profile.recoveredExamIndex() == exam) {
                    recoverableItemIdsByEnrollment.put(sectionEnrollmentId, gradeItemId);
                    profilesByEnrollment.put(sectionEnrollmentId, profile);
                }
            }
            loadedExams = Math.max(loadedExams, scores.size());
        }
        for (int exam = 1; exam <= loadedExams; exam++) {
            publishExam(sectionId, exam);
        }
        recoverableItemIdsByEnrollment.forEach((enrollmentId, gradeItemId) ->
                recordRecovery(gradeItemId, profilesByEnrollment.get(enrollmentId).recoveryScore()));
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

    private void publishExam(long sectionId, int sequenceNumber) {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("gradeType", "EXAM");
        request.put("sequenceNumber", sequenceNumber);
        session.api().post(DemoPersona.TEACHER, "/program-sections/" + sectionId + "/grade-items/publish", request);
    }

    private long loadExam(long sectionEnrollmentId, int sequenceNumber, LocalDate date, BigDecimal score) {
        Map<String, Object> gradeItem = new LinkedHashMap<>();
        gradeItem.put("type", "EXAM");
        gradeItem.put("sequenceNumber", sequenceNumber);
        gradeItem.put("date", date.atStartOfDay().toString());
        gradeItem.put("score", score);
        return session.api().post(DemoPersona.TEACHER, "/section-enrollments/" + sectionEnrollmentId + "/grade-items", gradeItem).get("id").asLong();
    }
}
