package com.red_escuela.backend.crm.offer.specialist;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetBalance;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetCategory;
import com.red_escuela.backend.crm.budget.specialist.DiscountBudgetBalanceFinder;
import com.red_escuela.backend.crm.offer.domain.DiscountOfferStatus;
import com.red_escuela.backend.crm.offer.dto.DiscountOfferTermsRequest;
import com.red_escuela.backend.crm.offer.entity.DiscountOffer;
import com.red_escuela.backend.crm.offer.exception.DiscountOfferAlreadyOpenException;
import com.red_escuela.backend.crm.offer.exception.DiscountOfferProspectLostException;
import com.red_escuela.backend.crm.offer.repository.DiscountOfferRepository;
import com.red_escuela.backend.enrollment.api.ProspectStatusReader;
import com.red_escuela.backend.identity.api.StudentFinder;
import com.red_escuela.backend.identity.specialist.CurrentPersonService;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;

@Component
public class DiscountOfferRequester {

    private final DiscountOfferEstimator estimator;
    private final DiscountOfferRepository offerRepository;
    private final DiscountBudgetBalanceFinder balanceFinder;
    private final StudentFinder studentFinder;
    private final ProspectStatusReader prospectStatusReader;
    private final CurrentPersonService currentPersonService;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public DiscountOfferRequester(DiscountOfferEstimator estimator, DiscountOfferRepository offerRepository,
                                  DiscountBudgetBalanceFinder balanceFinder, StudentFinder studentFinder,
                                  ProspectStatusReader prospectStatusReader, CurrentPersonService currentPersonService,
                                  AuditTrail auditTrail, Clock clock) {
        this.estimator = estimator;
        this.offerRepository = offerRepository;
        this.balanceFinder = balanceFinder;
        this.studentFinder = studentFinder;
        this.prospectStatusReader = prospectStatusReader;
        this.currentPersonService = currentPersonService;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public Long request(Long studentId, DiscountBudgetCategory category, Long discountDefinitionId, Long programId, Long courseId,
                        DiscountOfferTermsRequest terms, Integer coveredInstallments) {
        DiscountOfferQuote quote = estimator.quote(category, discountDefinitionId, programId, courseId, terms, coveredInstallments);
        studentFinder.requireById(studentId);
        if (prospectStatusReader.isLost(studentId)) {
            throw new DiscountOfferProspectLostException();
        }
        if (offerRepository.existsByStudentIdAndCategoryAndStatusIn(studentId, category, DiscountOfferStatus.OPEN)) {
            throw new DiscountOfferAlreadyOpenException();
        }
        Optional<DiscountBudgetBalance> balance = balanceFinder.findCurrent(quote.budgetLine());
        boolean overBudget = balance.map(found -> found.remaining().currency() == quote.cost().currency() && !found.covers(quote.cost())).orElse(false);
        DiscountOffer offer = DiscountOffer.request(studentId, category, quote.budgetLine(), quote.discountDefinitionId(), quote.discountName(), quote.offering(),
                quote.coveredInstallments(), quote.terms(), quote.cost(), overBudget, currentPersonService.resolveCurrentPerson().getId(),
                LocalDateTime.now(clock));
        try {
            offerRepository.saveAndFlush(offer);
        } catch (DataIntegrityViolationException duplicated) {
            throw new DiscountOfferAlreadyOpenException();
        }
        auditTrail.record(new AuditRecord(AuditAction.DISCOUNT_OFFER_REQUESTED, AuditEntityType.DISCOUNT_OFFER, offer.getId(), null,
                offer.auditSnapshot(), null));
        return offer.getId();
    }
}
