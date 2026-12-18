package com.red_escuela.backend.demo;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class DemoCanvasDataSeedIT extends AbstractFullDemoSeedIT {

    @Test
    void subdirectorAccountCanLogInWithTheSharedPassword() {
        assertThat(api.get("subdirector.demo", "/me").path("roles")).isNotEmpty();
    }

    @Test
    void demoTeacherLeadsBetweenThreeAndSixSections() {
        Integer programSections = jdbcTemplate.queryForObject("select count(*) from subject_section_instructor ssi join instructor i on i.id = ssi.instructor_id "
                + "join person p on p.id = i.person_id where p.username = 'docente.demo'", Integer.class);
        Integer courseSections = jdbcTemplate.queryForObject("select count(*) from course_section_instructor csi join instructor i on i.id = csi.instructor_id "
                + "join person p on p.id = i.person_id where p.username = 'docente.demo'", Integer.class);

        assertThat(programSections + courseSections).isBetween(3, 6);
    }

    @Test
    void everySectionStillHasALeadInstructor() {
        Integer sectionsWithoutLead = jdbcTemplate.queryForObject("select count(*) from subject_section s where not exists "
                + "(select 1 from subject_section_instructor i where i.program_section_id = s.id and i.role = 'LEAD')", Integer.class);

        assertThat(sectionsWithoutLead).isZero();
    }

    @Test
    void informativeSessionsHaveRegistrationsAndOneIsCancelled() {
        JsonNode scheduled = api.get("alumno.demo", "/informative-sessions?status=SCHEDULED");
        JsonNode cancelled = api.get("alumno.demo", "/informative-sessions?status=CANCELLED");

        assertThat(scheduled.size()).isGreaterThanOrEqualTo(3);
        assertThat(cancelled.size()).isGreaterThanOrEqualTo(1);
        long registeredByLearner = 0;
        for (JsonNode informativeSession : scheduled) {
            if (informativeSession.path("registeredByMe").asBoolean(false)) {
                registeredByLearner++;
            }
        }
        assertThat(registeredByLearner).isGreaterThanOrEqualTo(2);
    }

    @Test
    void prospectsHaveContactsTasksAndPendingApplications() {
        JsonNode prospects = api.get("preceptor.demo", "/prospects?page=0&size=50").path("items");
        assertThat(prospects.size()).isGreaterThanOrEqualTo(7);
        assertThat(api.get("preceptor.demo", "/program-enrollment-applications")).isNotEmpty();
        Integer contacts = jdbcTemplate.queryForObject("select count(*) from person_contact_note", Integer.class);
        Integer tasks = jdbcTemplate.queryForObject("select count(*) from person_follow_up_task", Integer.class);
        assertThat(contacts).isGreaterThanOrEqualTo(14);
        assertThat(tasks).isGreaterThanOrEqualTo(14);
    }

    @Test
    void discountBudgetsAndEntriesExist() {
        assertThat(api.get(DemoPersona.DIRECTOR, "/discount-budgets?page=0&size=20").path("items").size()).isGreaterThanOrEqualTo(4);
        Integer entries = jdbcTemplate.queryForObject("select count(*) from discount_budget_entry", Integer.class);
        assertThat(entries).isGreaterThanOrEqualTo(8);
    }

    @Test
    void invitationWavesAndBroadcastsAndNewsExist() {
        Set<String> waveStatuses = new HashSet<>();
        jdbcTemplate.queryForList("select status from invitation_wave", String.class).forEach(waveStatuses::add);
        assertThat(waveStatuses).contains("DRAFT");
        assertThat(waveStatuses.size()).isGreaterThanOrEqualTo(2);
        assertThat(api.get(DemoPersona.ADMIN, "/broadcasts?page=0&size=20").path("items").size()).isGreaterThanOrEqualTo(3);
        assertThat(api.get(DemoPersona.DIRECTOR, "/news-items").size()).isGreaterThanOrEqualTo(3);
    }

    @Test
    void learnerHasPaidAndOverdueInstallments() {
        long programEnrollmentId = api.get("alumno.demo", "/me/program-enrollments").get(0).get("id").asLong();
        JsonNode invoices = api.get(DemoPersona.ADMIN, "/program-enrollments/" + programEnrollmentId + "/invoices").path("invoices");
        Set<String> paymentStatuses = new HashSet<>();
        invoices.forEach(invoice -> paymentStatuses.add(invoice.path("paymentStatus").asString("")));

        assertThat(paymentStatuses).contains("PAID", "OVERDUE");
    }
}
