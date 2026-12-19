package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class StudentAcademicSignalsReaderIT extends AbstractIntegrationTest {

    @Autowired
    private StudentAcademicSignalsReader reader;

    @Test
    void readsSignalsWithoutDataForAnyProgram() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 18, 12, 0);
        Long termId = reader.resolveTermId(null, now);

        assertThat(reader.readSignals(null, termId == null ? 0L : termId, now)).isEmpty();
        assertThat(reader.readSignals(999999L, termId == null ? 0L : termId, now)).isEmpty();
    }
}
