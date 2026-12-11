package com.red_escuela.backend.billing.pricing.service;

import com.red_escuela.backend.academicstructure.api.OfferingCurrencyFinder;
import com.red_escuela.backend.billing.dto.CreatePaymentPlanOptionRequest;
import com.red_escuela.backend.billing.entity.PaymentPlanOption;
import com.red_escuela.backend.billing.repository.PaymentPlanOptionRepository;
import com.red_escuela.backend.billing.service.PaymentPlanOptionBuilder;
import com.red_escuela.backend.shared.domain.Currency;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CoursePaymentPlanOptionCreation {

    private final PaymentPlanOptionRepository paymentPlanOptionRepository;
    private final OfferingCurrencyFinder offeringCurrencyFinder;
    private final PaymentPlanOptionBuilder paymentPlanOptionBuilder;

    public CoursePaymentPlanOptionCreation(PaymentPlanOptionRepository paymentPlanOptionRepository, OfferingCurrencyFinder offeringCurrencyFinder,
                                         PaymentPlanOptionBuilder paymentPlanOptionBuilder) {
        this.paymentPlanOptionRepository = paymentPlanOptionRepository;
        this.offeringCurrencyFinder = offeringCurrencyFinder;
        this.paymentPlanOptionBuilder = paymentPlanOptionBuilder;
    }

    @Transactional
    public PaymentPlanOption create(Long courseId, CreatePaymentPlanOptionRequest request) {
        Currency currency = offeringCurrencyFinder.requireCourseCurrency(courseId);
        PaymentPlanOption option = paymentPlanOptionBuilder.build(request, currency);
        option.setCourseId(courseId);
        return paymentPlanOptionRepository.save(option);
    }
}
