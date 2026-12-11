package com.red_escuela.backend.demo;

import java.time.YearMonth;

public interface DemoBillingTimelineParticipant {

    void beforeIssuance(YearMonth month);

    void afterCollections(YearMonth month);
}
