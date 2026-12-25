package com.red_escuela.backend.demo;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class DemoFullSeedVolumesAndProfilesIT extends AbstractFullDemoSeedIT {
    @Autowired
    private DemoSeedSession session;

    @Test
    void fullSeedCreatesTheDatasetVolumesOfStudentsAndTeachers() {
        DemoDataset dataset = DemoDataset.of(DemoDataset.FULL);

        for (int index = 0; index < dataset.studentCount(); index++) {
            String username = DemoPeopleSeedStep.studentUsername(index);
            assertThat(jdbcTemplate.queryForObject("select count(*) from person where username = ?", Integer.class, username)).isEqualTo(1);
            assertThat(api.get(username, "/me/program-enrollments")).hasSize(1);
        }
        assertThat(jdbcTemplate.queryForObject("select count(*) from student", Integer.class)).isGreaterThanOrEqualTo(dataset.studentCount());
        assertThat(jdbcTemplate.queryForObject("select count(*) from instructor", Integer.class)).isGreaterThanOrEqualTo(dataset.teacherCount());
    }

    @Test
    void fullSeedGivesEveryEnrollmentOneOfTheAcademicProfiles() {
        DemoDataset dataset = DemoDataset.of(DemoDataset.FULL);
        Set<DemoAcademicProfile> profilesSeen = EnumSet.noneOf(DemoAcademicProfile.class);
        int rosterTotal = 0;

        for (Long sectionId : session.enrolledSectionIdsOf(dataset)) {
            if (!demoTeacherLeads(sectionId)) {
                continue;
            }
            JsonNode roster = api.get(DemoPersona.TEACHER, "/program-sections/" + sectionId + "/roster");
            assertThat(roster).isNotEmpty();
            rosterTotal += roster.size();
            Map<String, Object> scheme = jdbcTemplate.queryForMap("""
                    select es.name, es.min_regular_grade from subject_section ss
                    join subject s on s.id = ss.subject_id
                    join evaluation_scheme es on es.id = s.evaluation_scheme_id
                    where ss.id = ?""", sectionId);
            DemoEvaluationRegime regime = DemoEvaluationRegime.ofSchemeName((String) scheme.get("name"));
            int courseworkCount = regime == null ? 0 : regime.courseworkCount();
            BigDecimal minRegularGrade = (BigDecimal) scheme.get("min_regular_grade");
            for (JsonNode entry : roster) {
                long enrollmentId = entry.get("enrollmentId").asLong();
                if (belongsToPlanTransitionSeed(enrollmentId)) {
                    continue;
                }
                List<BigDecimal> scores = examScoresOf(enrollmentId);
                int absences = absencesOf(enrollmentId);
                DemoAcademicProfile profile = Arrays.stream(DemoAcademicProfile.values())
                        .filter(candidate -> candidate.absences() == absences && java.util.stream.IntStream.rangeClosed(1, 4).anyMatch(examCount -> sameScores(candidate.expectedExamScores(examCount, courseworkCount, minRegularGrade), scores)))
                        .findFirst()
                        .orElseThrow(() -> new AssertionError("Enrollment " + enrollmentId + " matches no academic profile: scores=" + scores + " absences=" + absences));
                profilesSeen.add(profile);
                assertThat(jdbcTemplate.queryForObject(
                        "select count(*) from attendance where program_section_enrollment_id = ?", Integer.class, enrollmentId))
                        .isEqualTo(DemoAttendanceSeedStep.CLASSES_PER_SECTION);
            }
        }
        assertThat(profilesSeen).isNotEmpty();
        assertThat(rosterTotal).isPositive();
    }

    private boolean belongsToPlanTransitionSeed(long enrollmentId) {
        Integer owned = jdbcTemplate.queryForObject("""
                select count(*) from subject_section_enrollment c join student s on s.id = c.student_id
                join person p on p.id = s.person_id
                where c.id = ? and p.username like ?""", Integer.class, enrollmentId,
                DemoPlanTransitionStudentsSeeder.USERNAME_PREFIX + "%");
        return owned != null && owned > 0;
    }

    private List<BigDecimal> examScoresOf(long enrollmentId) {
        List<JsonNode> items = new ArrayList<>();
        api.get(DemoPersona.ADMIN, "/section-enrollments/" + enrollmentId + "/grade-items").forEach(items::add);
        return items.stream()
                .filter(item -> "EXAM".equals(item.path("type").asString("")))
                .sorted(Comparator.comparingInt(item -> item.path("sequenceNumber").asInt(0)))
                .map(item -> item.get("score").decimalValue())
                .toList();
    }

    private int absencesOf(long enrollmentId) {
        return jdbcTemplate.queryForObject(
                "select count(*) from attendance where program_section_enrollment_id = ? and status = 'ABSENT'", Integer.class, enrollmentId);
    }

    private boolean sameScores(List<BigDecimal> expected, List<BigDecimal> actual) {
        if (expected.size() != actual.size()) {
            return false;
        }
        for (int index = 0; index < expected.size(); index++) {
            if (expected.get(index).compareTo(actual.get(index)) != 0) {
                return false;
            }
        }
        return true;
    }

    private boolean demoTeacherLeads(long sectionId) {
        return jdbcTemplate.queryForObject("select count(*) from subject_section_instructor ssi join instructor i on i.id = ssi.instructor_id join person p on p.id = i.person_id "
                + "where p.username = 'docente.demo' and ssi.program_section_id = ?", Integer.class, sectionId) > 0;
    }
}
