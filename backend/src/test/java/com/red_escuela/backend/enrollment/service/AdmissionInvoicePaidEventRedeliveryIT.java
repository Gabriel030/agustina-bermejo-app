package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.events.AdmissionInvoicePaidEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.modulith.events.EventPublication;
import org.springframework.modulith.events.IncompleteEventPublications;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.util.StreamUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@ActiveProfiles("test")
class AdmissionInvoicePaidEventRedeliveryIT extends AbstractIntegrationTest {

    private static final String OLD_TYPE = "com.red_escuela.backend.billing.events.AdmissionInvoicePaidEvent";
    private static final long INVOICE_WITHOUT_APPLICATIONS = 987_654_321L;

    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private IncompleteEventPublications incompleteEventPublications;

    private final UUID courseListenerPublication = UUID.randomUUID();
    private final UUID programListenerPublication = UUID.randomUUID();

    @AfterEach
    void deleteSeededPublications() {
        jdbcTemplate.update("delete from event_publication where id in (?, ?)", courseListenerPublication, programListenerPublication);
    }

    @Test
    void incompletePublicationsStoredWithTheOldTypeAreRedeliveredToTheirListenersAfterTheRenameMigration() throws IOException {
        insertIncompletePublicationWithOldTypes(courseListenerPublication, CourseEnrollmentAdmissionPaymentListener.class, "confirmCourseEnrollmentOfPaidAdmission");
        insertIncompletePublicationWithOldTypes(programListenerPublication, ProgramEnrollmentAdmissionPaymentListener.class, "confirmEnrollmentOfPaidAdmission");

        jdbcTemplate.execute(StreamUtils.copyToString(new ClassPathResource("db/migration/V527__rename_admission_invoice_paid_event_type.sql").getInputStream(), StandardCharsets.UTF_8));
        incompleteEventPublications.resubmitIncompletePublications(this::isAdmissionInvoicePaidEvent);

        await().until(() -> countOf(courseListenerPublication, programListenerPublication) == 0);
    }

    private boolean isAdmissionInvoicePaidEvent(EventPublication publication) {
        return publication.getEvent() instanceof AdmissionInvoicePaidEvent event && event.invoiceId() == INVOICE_WITHOUT_APPLICATIONS;
    }

    private long countOf(UUID first, UUID second) {
        return jdbcTemplate.queryForObject("select count(*) from event_publication where id in (?, ?)", Long.class, first, second);
    }

    private void insertIncompletePublicationWithOldTypes(UUID id, Class<?> listener, String method) {
        String listenerId = listener.getName() + "." + method + "(" + OLD_TYPE + ")";
        jdbcTemplate.update("insert into event_publication (id, listener_id, event_type, serialized_event, publication_date) values (?, ?, ?, ?, now())",
                id, listenerId, OLD_TYPE,
                "{\"correlationId\":\"smoke\",\"occurredAt\":\"2027-03-01T10:00:00Z\",\"invoiceId\":" + INVOICE_WITHOUT_APPLICATIONS + "}");
    }
}
