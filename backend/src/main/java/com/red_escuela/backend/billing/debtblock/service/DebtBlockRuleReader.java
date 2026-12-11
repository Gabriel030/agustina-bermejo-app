package com.red_escuela.backend.billing.debtblock.service;

import com.red_escuela.backend.billing.debtblock.dto.DebtBlockRuleResponse;
import com.red_escuela.backend.billing.debtblock.repository.DebtBlockRuleRepository;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
public class DebtBlockRuleReader {

    private final DebtBlockRuleRepository repository;
    private final CurrentBillingModePort billingMode;

    public DebtBlockRuleReader(DebtBlockRuleRepository repository, CurrentBillingModePort billingMode) {
        this.repository = repository;
        this.billingMode = billingMode;
    }

    @Transactional(readOnly = true)
    public List<DebtBlockRuleResponse> readAll() {
        BillingMode mode = billingMode.currentMode();
        return repository.findAll().stream().sorted(Comparator.comparing(rule -> rule.getContext().ordinal()))
                .map(rule -> DebtBlockRuleResponse.from(rule, mode)).toList();
    }
}
