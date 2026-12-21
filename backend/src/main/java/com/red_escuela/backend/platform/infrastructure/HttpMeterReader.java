package com.red_escuela.backend.platform.infrastructure;

import com.red_escuela.backend.platform.domain.CumulativeCounters;
import com.red_escuela.backend.platform.domain.ErrorCounter;
import com.red_escuela.backend.platform.domain.RequestCounter;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Component
public class HttpMeterReader {

    private static final String REQUESTS_METER = "http.server.requests";
    private static final String ERRORS_METER = "api.errors";

    private final MeterRegistry meterRegistry;

    public HttpMeterReader(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    public CumulativeCounters<RequestCounter> readRequestCounters() {
        Map<RequestCounter, Long> counters = new HashMap<>();
        for (Timer timer : meterRegistry.find(REQUESTS_METER).timers()) {
            Optional<RequestCounter> key = requestCounterOf(timer);
            key.ifPresent(counter -> counters.merge(counter, timer.count(), Long::sum));
        }
        return new CumulativeCounters<>(counters);
    }

    public CumulativeCounters<ErrorCounter> readErrorCounters() {
        Map<ErrorCounter, Long> counters = new HashMap<>();
        for (Counter counter : meterRegistry.find(ERRORS_METER).counters()) {
            Optional<ErrorCounter> key = errorCounterOf(counter);
            key.ifPresent(errorCounter -> counters.merge(errorCounter, (long) counter.count(), Long::sum));
        }
        return new CumulativeCounters<>(counters);
    }

    private static Optional<RequestCounter> requestCounterOf(Timer timer) {
        String method = timer.getId().getTag("method");
        String uri = timer.getId().getTag("uri");
        String status = timer.getId().getTag("status");
        if (method == null || uri == null || status == null || status.isEmpty() || !Character.isDigit(status.charAt(0))) {
            return Optional.empty();
        }
        return Optional.of(new RequestCounter(method, uri, Character.digit(status.charAt(0), 10)));
    }

    private static Optional<ErrorCounter> errorCounterOf(Counter counter) {
        String status = counter.getId().getTag("status");
        String code = counter.getId().getTag("code");
        if (status == null || code == null || !status.matches("\\d{3}")) {
            return Optional.empty();
        }
        return Optional.of(new ErrorCounter(Integer.parseInt(status), code));
    }
}
