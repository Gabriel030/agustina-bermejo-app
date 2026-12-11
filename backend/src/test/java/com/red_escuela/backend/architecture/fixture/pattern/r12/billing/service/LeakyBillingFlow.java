package com.red_escuela.backend.architecture.fixture.pattern.r12.billing.service;

import com.red_escuela.backend.architecture.fixture.pattern.r12.identity.entity.ForeignPersonRecord;
import com.red_escuela.backend.architecture.fixture.pattern.r12.identity.repository.ForeignPersonRepository;
import com.red_escuela.backend.architecture.fixture.pattern.r12.identity.specialist.ForeignPersonSpecialist;
import com.red_escuela.backend.architecture.fixture.pattern.r12.identity.service.ForeignPersonService;

public class LeakyBillingFlow {
    ForeignPersonRecord foreignPersonRecord;
    ForeignPersonRepository foreignPersonRepository;
    ForeignPersonSpecialist foreignPersonSpecialist;
    ForeignPersonService foreignPersonService;
}
