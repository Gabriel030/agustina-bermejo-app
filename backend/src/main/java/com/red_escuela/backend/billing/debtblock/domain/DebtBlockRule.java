package com.red_escuela.backend.billing.debtblock.domain;

import com.red_escuela.backend.billing.invoice.domain.InvoiceType;
import com.red_escuela.backend.shared.module.DebtBlockContext;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Getter
@Entity
@Table(name = "debt_block_rule")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DebtBlockRule {

    @Id
    @Enumerated(EnumType.STRING)
    @Column(name = "context", nullable = false, length = 30)
    private DebtBlockContext context;

    @Column(name = "blocks", nullable = false)
    private boolean blocks;

    @Column(name = "max_overdue_documents", nullable = false)
    private int maxOverdueDocuments;

    @Column(name = "counted_invoice_types", length = 300)
    private String countedInvoiceTypes;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "updated_by_id")
    private Long updatedById;

    public static DebtBlockRule of(DebtBlockContext context, boolean blocks, int maxOverdueDocuments, List<InvoiceType> countedTypes,
                                   LocalDateTime changedAt, Long actorPersonId) {
        DebtBlockRule rule = new DebtBlockRule();
        rule.context = context;
        rule.change(blocks, maxOverdueDocuments, countedTypes, changedAt, actorPersonId);
        return rule;
    }

    public void change(boolean blocks, int maxOverdueDocuments, List<InvoiceType> countedTypes, LocalDateTime changedAt, Long actorPersonId) {
        this.blocks = blocks;
        this.maxOverdueDocuments = maxOverdueDocuments;
        this.countedInvoiceTypes = countedTypes.isEmpty() ? null : countedTypes.stream().distinct().sorted().map(Enum::name).collect(Collectors.joining(","));
        this.updatedAt = changedAt;
        this.updatedById = actorPersonId;
    }

    public List<InvoiceType> countedTypes() {
        if (countedInvoiceTypes == null || countedInvoiceTypes.isBlank()) {
            return List.of();
        }
        return Arrays.stream(countedInvoiceTypes.split(",")).map(InvoiceType::valueOf).toList();
    }

    public Set<String> countedTypeNames() {
        return countedTypes().stream().map(Enum::name).collect(Collectors.toSet());
    }
}
