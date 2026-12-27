package com.red_escuela.backend.crm.offer.entity;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetCategory;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetLine;
import com.red_escuela.backend.crm.offer.domain.DiscountOfferStatus;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.module.DiscountTerms;
import com.red_escuela.backend.shared.pricing.OfferingReference;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Optional;

@Entity
@Table(name = "discount_offer")
@Getter
@NoArgsConstructor
public class DiscountOffer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 30)
    private DiscountBudgetCategory category;

    @Enumerated(EnumType.STRING)
    @Column(name = "budget_line", nullable = false, length = 30)
    private DiscountBudgetLine budgetLine;

    @Column(name = "discount_definition_id", nullable = false)
    private Long discountDefinitionId;

    @Column(name = "discount_name", nullable = false, length = 200)
    private String discountName;

    @Column(name = "program_id")
    private Long programId;

    @Column(name = "course_id")
    private Long courseId;

    @Column(name = "covered_installments", nullable = false)
    private int coveredInstallments;

    @Embedded
    @AttributeOverride(name = "fraction", column = @Column(name = "terms_percentage", precision = 8, scale = 6))
    private Percentage termsPercentage;

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "amount", column = @Column(name = "terms_amount", precision = 14, scale = 2)),
            @AttributeOverride(name = "currency", column = @Column(name = "terms_currency", length = 3))})
    private Money termsAmount;

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "amount", column = @Column(name = "estimated_cost", nullable = false, precision = 14, scale = 2)),
            @AttributeOverride(name = "currency", column = @Column(name = "currency", nullable = false, length = 3))})
    private Money estimatedCost;

    @Column(name = "over_budget", nullable = false)
    private boolean overBudget;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private DiscountOfferStatus status;

    @Column(name = "budget_id")
    private Long budgetId;

    @Column(name = "reserved_as_exception", nullable = false)
    private boolean reservedAsException;

    @Column(name = "decision_reason", length = 500)
    private String decisionReason;

    @Column(name = "requested_by_person_id", nullable = false)
    private Long requestedByPersonId;

    @Column(name = "requested_at", nullable = false)
    private LocalDateTime requestedAt;

    @Column(name = "decided_by_person_id")
    private Long decidedByPersonId;

    @Column(name = "decided_at")
    private LocalDateTime decidedAt;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @Column(name = "closed_at")
    private LocalDateTime closedAt;

    @Column(name = "grant_failure_code", length = 100)
    private String grantFailureCode;

    @Column(name = "grant_failure_message", length = 500)
    private String grantFailureMessage;

    @Column(name = "student_discount_id")
    private Long studentDiscountId;

    @Column(name = "authorization_request_id")
    private Long authorizationRequestId;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    public static DiscountOffer request(Long studentId, DiscountBudgetCategory category, DiscountBudgetLine budgetLine, Long discountDefinitionId, String discountName,
                                        OfferingReference offering, int coveredInstallments, Optional<DiscountTerms> terms,
                                        Money estimatedCost, boolean overBudget, Long requestedByPersonId, LocalDateTime now) {
        DiscountOffer offer = new DiscountOffer();
        offer.studentId = studentId;
        offer.category = category;
        offer.budgetLine = budgetLine;
        offer.discountDefinitionId = discountDefinitionId;
        offer.discountName = discountName;
        offer.programId = offering.programId();
        offer.courseId = offering.courseId();
        offer.coveredInstallments = coveredInstallments;
        terms.ifPresent(value -> {
            offer.termsPercentage = value.percentage().orElse(null);
            offer.termsAmount = value.amount().orElse(null);
        });
        offer.estimatedCost = estimatedCost;
        offer.overBudget = overBudget;
        offer.status = DiscountOfferStatus.REQUESTED;
        offer.requestedByPersonId = requestedByPersonId;
        offer.requestedAt = now;
        return offer;
    }

    public void approve(Long budgetId, boolean asException, String reason, Long decidedByPersonId, LocalDateTime now,
                        LocalDateTime expiresAt) {
        this.status = DiscountOfferStatus.APPROVED;
        this.budgetId = budgetId;
        this.reservedAsException = asException;
        this.decisionReason = reason;
        this.decidedByPersonId = decidedByPersonId;
        this.decidedAt = now;
        this.expiresAt = expiresAt;
    }

    public void reject(String reason, Long decidedByPersonId, LocalDateTime now) {
        this.status = DiscountOfferStatus.REJECTED;
        this.decisionReason = reason;
        this.decidedByPersonId = decidedByPersonId;
        this.decidedAt = now;
        this.closedAt = now;
    }

    public void expire(LocalDateTime now) {
        this.status = DiscountOfferStatus.EXPIRED;
        this.closedAt = now;
    }

    public void cancel(LocalDateTime now) {
        this.status = DiscountOfferStatus.CANCELLED;
        this.closedAt = now;
    }

    public boolean isForProgram(Long candidateProgramId) {
        return programId != null && programId.equals(candidateProgramId);
    }

    public void markGranted(Long studentDiscountId, LocalDateTime now) {
        this.status = DiscountOfferStatus.GRANTED;
        this.studentDiscountId = studentDiscountId;
        this.closedAt = now;
    }

    public void markGrantFailed(String code, String message) {
        this.status = DiscountOfferStatus.GRANT_FAILED;
        this.grantFailureCode = code;
        this.grantFailureMessage = message.length() > 500 ? message.substring(0, 500) : message;
    }

    public void markAwaitingAuthorization(Long authorizationRequestId) {
        this.status = DiscountOfferStatus.AWAITING_AUTHORIZATION;
        this.authorizationRequestId = authorizationRequestId;
    }

    public boolean holdsReservation() {
        return DiscountOfferStatus.HOLDING_RESERVATION.contains(status) && budgetId != null;
    }

    public boolean exceeds(Percentage threshold) {
        return termsPercentage == null || termsPercentage.exceeds(threshold);
    }

    public boolean hasVersion(long expected) {
        return version == expected;
    }

    public OfferingReference offering() {
        return programId != null ? OfferingReference.ofProgram(programId) : OfferingReference.ofCourse(courseId);
    }

    public Optional<DiscountTerms> terms() {
        if (termsPercentage != null) {
            return Optional.of(DiscountTerms.ofPercentage(termsPercentage));
        }
        return Optional.ofNullable(termsAmount).map(DiscountTerms::ofAmount);
    }

    public String auditSnapshot() {
        return "status=" + status + ",cost=" + estimatedCost.amount().toPlainString() + " " + estimatedCost.currency() + ",over=" + overBudget
                + (budgetId == null ? "" : ",budget=" + budgetId + ",exception=" + reservedAsException);
    }
}
