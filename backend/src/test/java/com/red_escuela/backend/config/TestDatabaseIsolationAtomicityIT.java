package com.red_escuela.backend.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class TestDatabaseIsolationAtomicityIT extends AbstractIntegrationTest {
    private static final int RESTORES = 40;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void aConcurrentReaderNeverSeesTheSeededPlatformFeaturesEmptyWhileTheStateIsRestored() throws Exception {
        AtomicBoolean running = new AtomicBoolean(true);
        AtomicInteger emptyReads = new AtomicInteger();
        Thread reader = new Thread(() -> {
            while (running.get()) {
                Integer features = jdbc.queryForObject("select count(*) from platform_feature", Integer.class);
                if (features == null || features == 0) {
                    emptyReads.incrementAndGet();
                }
            }
        });
        reader.start();

        for (int restore = 0; restore < RESTORES; restore++) {
            TestDatabaseIsolation.restoreNow();
        }
        running.set(false);
        reader.join();

        assertThat(emptyReads.get()).isZero();
    }
}
