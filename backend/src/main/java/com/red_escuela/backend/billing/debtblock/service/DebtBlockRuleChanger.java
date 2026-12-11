package com.red_escuela.backend.billing.debtblock.service;

import com.red_escuela.backend.billing.debtblock.domain.DebtBlockRule;
import com.red_escuela.backend.billing.debtblock.dto.ChangeDebtBlockRuleRequest;
import com.red_escuela.backend.billing.debtblock.dto.DebtBlockRuleResponse;
import com.red_escuela.backend.billing.debtblock.repository.DebtBlockRuleRepository;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import com.red_escuela.backend.shared.module.DebtBlockContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class DebtBlockRuleChanger {

    private final DebtBlockRuleRepository repository;
    private final CurrentBillingModePort billingMode;
    private final CurrentActorFinder currentActorFinder;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public DebtBlockRuleChanger(DebtBlockRuleRepository repository, CurrentBillingModePort billingMode, CurrentActorFinder currentActorFinder,
                                AuditTrail auditTrail, Clock clock) {
        this.repository = repository;
        this.billingMode = billingMode;
        this.currentActorFinder = currentActorFinder;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public DebtBlockRuleResponse change(DebtBlockContext context, ChangeDebtBlockRuleRequest request) {
        DebtBlockRule rule = repository.findById(context).orElseThrow();
        String before = snapshotOf(rule);
        rule.change(request.blocks(), request.maxOverdueDocuments(), request.countedInvoiceTypesOrAll(), LocalDateTime.now(clock), currentActorFinder.currentPersonId());
        DebtBlockRule saved = repository.saveAndFlush(rule);
        auditTrail.record(new AuditRecord(AuditAction.DEBT_BLOCK_RULE_CHANGED, AuditEntityType.DEBT_BLOCK_RULE, (long) context.ordinal() + 1,
                before, snapshotOf(saved), request.reason()));
        return DebtBlockRuleResponse.from(saved, billingMode.currentMode());
    }

    private String snapshotOf(DebtBlockRule rule) {
        return "{\"context\":\"" + rule.getContext() + "\",\"blocks\":" + rule.isBlocks() + ",\"maxOverdueDocuments\":" + rule.getMaxOverdueDocuments()
                + ",\"countedInvoiceTypes\":\"" + (rule.getCountedInvoiceTypes() == null ? "ALL" : rule.getCountedInvoiceTypes()) + "\"}";
    }
}
