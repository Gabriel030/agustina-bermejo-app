package com.red_escuela.backend.platform.infrastructure;

import com.red_escuela.backend.platform.domain.CumulativeCounters;
import com.red_escuela.backend.platform.domain.ErrorCounter;
import com.red_escuela.backend.platform.domain.RequestCounter;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class HttpMeterReaderTest {

    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private final HttpMeterReader reader = new HttpMeterReader(registry);

    private void request(String method, String uri, String status, String outcome) {
        registry.timer("http.server.requests", "method", method, "uri", uri, "status", status, "outcome", outcome, "exception", "none")
                .record(Duration.ofMillis(5));
    }

    @Test
    void givenRequestsWithDifferentExactStatuses_whenRead_thenTheyAreGroupedByStatusClass() {
        request("GET", "/students/{id}", "200", "SUCCESS");
        request("GET", "/students/{id}", "204", "SUCCESS");
        request("GET", "/students/{id}", "404", "CLIENT_ERROR");
        request("GET", "/students/{id}", "UNKNOWN", "UNKNOWN");

        CumulativeCounters<RequestCounter> counters = reader.readRequestCounters();

        assertThat(counters.values())
                .containsEntry(new RequestCounter("GET", "/students/{id}", 2), 2L)
                .containsEntry(new RequestCounter("GET", "/students/{id}", 4), 1L)
                .hasSize(2);
    }

    @Test
    void givenTwoWindows_whenDeltaIsTaken_thenTheSecondOnlyCountsWhatIsNew() {
        request("GET", "/a", "200", "SUCCESS");
        request("GET", "/a", "200", "SUCCESS");
        CumulativeCounters<RequestCounter> first = reader.readRequestCounters();
        request("GET", "/a", "200", "SUCCESS");
        request("GET", "/a", "500", "SERVER_ERROR");

        CumulativeCounters<RequestCounter> second = reader.readRequestCounters();

        assertThat(second.deltaSince(first))
                .containsEntry(new RequestCounter("GET", "/a", 2), 1L)
                .containsEntry(new RequestCounter("GET", "/a", 5), 1L);
    }

    @Test
    void givenBusinessErrors_whenRead_thenTheyAreKeyedByStatusAndCode() {
        registry.counter("api.errors", "status", "409", "code", "DUPLICATE").increment(3);
        registry.counter("api.errors", "status", "oops", "code", "X").increment();

        assertThat(reader.readErrorCounters().values()).containsOnly(Map.entry(new ErrorCounter(409, "DUPLICATE"), 3L));
    }
}
