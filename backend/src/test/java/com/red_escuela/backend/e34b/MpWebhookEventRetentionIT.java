package com.red_escuela.backend.e34b;

import com.red_escuela.backend.billing.payment.service.MpWebhookEventRetentionJob;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.shared.time.MutableClock;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class MpWebhookEventRetentionIT extends AbstractIntegrationTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2029, 6, 15, 3, 50);
    private static final String PREFIX = "retention-it-";

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private MpWebhookEventRetentionJob job;

    @AfterEach
    void removeInsertedEvents() {
        jdbc.update("delete from mp_webhook_received_event where x_request_id like ?", PREFIX + "%");
    }

    @Test
    void onlyProcessedEventsOlderThanTwentyFourMonthsArePurged() {
        MutableClock.INSTANCE.setDateTime(NOW);
        insert("old-processed", NOW.minusMonths(25), "PROCESSED");
        insert("old-pending", NOW.minusMonths(25), "RECEIVED");
        insert("recent-processed", NOW.minusMonths(23), "PROCESSED");

        job.deleteExpiredEvents();

        assertThat(remaining()).containsExactly(PREFIX + "old-pending", PREFIX + "recent-processed");
    }

    private void insert(String name, LocalDateTime receivedAt, String status) {
        jdbc.update("insert into mp_webhook_received_event (received_at, x_signature, x_request_id, mp_payment_id, billing_mode_at_receipt, processing_status) "
                + "values (?, 's', ?, '1', 'FULL', ?)", receivedAt, PREFIX + name, status);
    }

    private List<String> remaining() {
        return jdbc.queryForList("select x_request_id from mp_webhook_received_event where x_request_id like ? order by x_request_id", String.class, PREFIX + "%");
    }
}
