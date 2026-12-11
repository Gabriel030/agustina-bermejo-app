package com.red_escuela.backend.architecture.fixture.pattern.r12.billing.service;

import com.red_escuela.backend.architecture.fixture.pattern.r12.identity.api.ForeignPersonFinder;
import com.red_escuela.backend.architecture.fixture.pattern.r12.identity.entity.ForeignPersonStatus;
import com.red_escuela.backend.architecture.fixture.pattern.r12.shared.SharedMoneyRecord;
import com.red_escuela.backend.architecture.fixture.pattern.r12.billing.entity.OwnInvoiceRecord;

public class CleanBillingFlow {
    ForeignPersonFinder foreignPersonFinder;
    ForeignPersonStatus foreignPersonStatus;
    SharedMoneyRecord sharedMoneyRecord;
    OwnInvoiceRecord ownInvoiceRecord;
}
