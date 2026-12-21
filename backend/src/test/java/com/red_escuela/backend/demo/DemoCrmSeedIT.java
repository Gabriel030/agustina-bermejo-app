package com.red_escuela.backend.demo;

import com.red_escuela.backend.shared.time.ApplicationTime;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;
import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@TestPropertySource(properties = "demo.dataset=ci")
class DemoCrmSeedIT extends AbstractFullDemoSeedIT {

    private static final String LEAD_EMAIL_FILTER = "p.email like '%@interesados.demo.local'";
    private static final int SEEDED_LEADS = 16;

    @Test
    void leadsAreSeededInSeveralFunnelStages() {
        List<String> stages = jdbcTemplate.queryForList("select f.stage from prospect_follow_up f join student s on s.id = f.student_id "
                + "join person p on p.id = s.person_id where " + LEAD_EMAIL_FILTER, String.class);

        assertThat(stages).hasSize(SEEDED_LEADS);
        assertThat(Set.copyOf(stages)).contains("NEW", "CONTACTED", "MEETING", "DOCUMENTATION", "APPLICATION_SUBMITTED", "LOST");
    }

    @Test
    void funnelMatchesTheCanvasWithThirteenActiveAndThreeLostLeads() {
        List<String> stages = jdbcTemplate.queryForList("select f.stage from prospect_follow_up f join student s on s.id = f.student_id "
                + "join person p on p.id = s.person_id where " + LEAD_EMAIL_FILTER, String.class);
        Map<String, Long> leadsByStage = stages.stream().collect(Collectors.groupingBy(stage -> stage, Collectors.counting()));

        assertThat(leadsByStage).containsExactlyInAnyOrderEntriesOf(Map.of(
                "NEW", 3L, "CONTACTED", 3L, "MEETING", 3L, "DOCUMENTATION", 2L, "APPLICATION_SUBMITTED", 2L, "LOST", 3L));
    }

    @Test
    void activeLeadsAreSplitBetweenStaffOwnersAndUnassigned() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("select coalesce(a.username, 'unassigned') as owner, count(*) as leads "
                + "from prospect_follow_up f join student s on s.id = f.student_id join person p on p.id = s.person_id "
                + "left join person a on a.id = f.assigned_person_id where " + LEAD_EMAIL_FILTER + " and f.stage <> 'LOST' "
                + "group by coalesce(a.username, 'unassigned')");
        Map<String, Long> leadsByOwner = rows.stream()
                .collect(Collectors.toMap(row -> (String) row.get("owner"), row -> ((Number) row.get("leads")).longValue()));

        assertThat(leadsByOwner).containsExactlyInAnyOrderEntriesOf(Map.of(DemoPersona.ADMIN, 6L, "preceptor.demo", 3L, "unassigned", 4L));
    }

    @Test
    void lostLeadsKeepTheirLossReasons() {
        List<String> reasons = jdbcTemplate.queryForList("select f.loss_reason from prospect_follow_up f join student s on s.id = f.student_id "
                + "join person p on p.id = s.person_id where " + LEAD_EMAIL_FILTER + " and f.stage = 'LOST'", String.class);

        assertThat(reasons).containsExactlyInAnyOrder("COST", "NO_RESPONSE", "OTHER_INSTITUTION");
    }

    @Test
    void everyLeadHasAtLeastTwoAdmissionContactsAndAllContactTypesAreUsed() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("select p.id as person_id, count(*) as contacts "
                + "from person p join person_contact_note n on n.person_id = p.id and n.context = 'ADMISSION' where " + LEAD_EMAIL_FILTER
                + " group by p.id");
        List<String> types = jdbcTemplate.queryForList("select distinct n.type from person p join person_contact_note n on n.person_id = p.id "
                + "and n.context = 'ADMISSION' where " + LEAD_EMAIL_FILTER, String.class);

        assertThat(rows).hasSize(SEEDED_LEADS);
        rows.forEach(row -> assertThat(((Number) row.get("contacts")).intValue()).isGreaterThanOrEqualTo(2));
        assertThat(types).contains("CALL", "MESSAGE", "VISIT", "NOTE");
    }

    @Test
    void leadsHaveOverdueOpenTasksAndCompletedTasks() {
        String today = ApplicationTime.today().toString();
        Integer overdueOpen = jdbcTemplate.queryForObject("select count(*) from person_follow_up_task t join person p on p.id = t.person_id "
                + "where " + LEAD_EMAIL_FILTER + " and t.context = 'ADMISSION' and t.status = 'OPEN' and t.due_date < cast(? as date)", Integer.class, today);
        Integer upcomingOpen = jdbcTemplate.queryForObject("select count(*) from person_follow_up_task t join person p on p.id = t.person_id "
                + "where " + LEAD_EMAIL_FILTER + " and t.context = 'ADMISSION' and t.status = 'OPEN' and t.due_date >= cast(? as date)", Integer.class, today);
        List<Map<String, Object>> completed = jdbcTemplate.queryForList("select t.completed_at, t.completed_by_person_id from person_follow_up_task t "
                + "join person p on p.id = t.person_id where " + LEAD_EMAIL_FILTER + " and t.context = 'ADMISSION' and t.status = 'DONE'");

        assertThat(overdueOpen).isPositive();
        assertThat(upcomingOpen).isEqualTo(SEEDED_LEADS);
        assertThat(completed).isNotEmpty();
        completed.forEach(row -> {
            assertThat(row.get("completed_at")).isNotNull();
            assertThat(row.get("completed_by_person_id")).isNotNull();
        });
    }

    @Test
    void everyOpenTaskIsAssignedToAStaffMemberWhoCanSeeIt() {
        Set<String> assignees = jdbcTemplate.queryForList("select distinct a.username from person_follow_up_task t join person p on p.id = t.person_id "
                + "join person a on a.id = t.assignee_person_id where " + LEAD_EMAIL_FILTER, String.class).stream().collect(Collectors.toSet());

        assertThat(assignees).containsExactlyInAnyOrder(DemoPersona.ADMIN, "preceptor.demo");
        for (String assignee : assignees) {
            JsonNode mine = api.get(assignee, "/prospect-tasks/mine?page=0&size=50");
            assertThat(mine.path("items")).isNotEmpty();
        }
    }

    @Test
    void prospectListExposesTheSeededLeadsToStaff() {
        JsonNode prospects = api.get(DemoPersona.ADMIN, "/prospects?page=0&size=50").path("items");

        assertThat(prospects.size()).isGreaterThanOrEqualTo(SEEDED_LEADS);
    }

    @Test
    void informativeSessionsCoverScheduledCancelledAndRegistrations() {
        Map<String, Long> byStatus = jdbcTemplate.queryForList("select status, count(*) as total from informative_session group by status").stream()
                .collect(Collectors.toMap(row -> (String) row.get("status"), row -> ((Number) row.get("total")).longValue()));
        Integer registrations = jdbcTemplate.queryForObject("select count(*) from informative_session_registration", Integer.class);
        Integer sessionsWithRegistrations = jdbcTemplate.queryForObject("select count(distinct session_id) from informative_session_registration", Integer.class);

        assertThat(byStatus.get("SCHEDULED")).isGreaterThanOrEqualTo(3L);
        assertThat(byStatus.get("CANCELLED")).isGreaterThanOrEqualTo(1L);
        assertThat(registrations).isGreaterThanOrEqualTo(7);
        assertThat(sessionsWithRegistrations).isGreaterThanOrEqualTo(3);
    }

    @Test
    void informativeSessionsMixOnlineAndInPersonModalities() {
        List<String> modalities = jdbcTemplate.queryForList("select distinct modality from informative_session", String.class);

        assertThat(modalities).containsExactlyInAnyOrder("ONLINE", "IN_PERSON");
    }

    @Test
    void discountBudgetsHaveEntriesOfEveryTypeAndAnApprovedException() {
        Integer budgets = jdbcTemplate.queryForObject("select count(*) from discount_budget", Integer.class);
        List<String> entryTypes = jdbcTemplate.queryForList("select distinct type from discount_budget_entry", String.class);
        Integer exceptionsWithReason = jdbcTemplate.queryForObject("select count(*) from discount_budget_entry where is_exception and length(trim(reason)) > 0", Integer.class);

        assertThat(budgets).isGreaterThanOrEqualTo(4);
        assertThat(entryTypes).containsExactlyInAnyOrder("RESERVATION", "CONSUMPTION", "RELEASE");
        assertThat(exceptionsWithReason).isPositive();
        assertThat(api.get(DemoPersona.DIRECTOR, "/discount-budgets?page=0&size=20").path("items").size()).isGreaterThanOrEqualTo(4);
    }

    @Test
    void seedingAgainDoesNotDuplicateTheCrmData() {
        Integer prospectsBefore = jdbcTemplate.queryForObject("select count(*) from prospect_follow_up", Integer.class);
        Integer tasksBefore = jdbcTemplate.queryForObject("select count(*) from person_follow_up_task", Integer.class);
        Integer sessionsBefore = jdbcTemplate.queryForObject("select count(*) from informative_session", Integer.class);

        seedAgain();

        assertThat(jdbcTemplate.queryForObject("select count(*) from prospect_follow_up", Integer.class)).isEqualTo(prospectsBefore);
        assertThat(jdbcTemplate.queryForObject("select count(*) from person_follow_up_task", Integer.class)).isEqualTo(tasksBefore);
        assertThat(jdbcTemplate.queryForObject("select count(*) from informative_session", Integer.class)).isEqualTo(sessionsBefore);
    }
}
