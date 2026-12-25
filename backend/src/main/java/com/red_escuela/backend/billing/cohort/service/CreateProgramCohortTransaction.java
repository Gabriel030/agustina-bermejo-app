package com.red_escuela.backend.billing.cohort.service;

import com.red_escuela.backend.billing.configuration.domain.CohortEntryDiscount;
import com.red_escuela.backend.billing.configuration.domain.ConfigurationTopic;
import com.red_escuela.backend.billing.configuration.policy.ChangeBillingConfigurationCommand;
import com.red_escuela.backend.billing.configuration.service.BillingActorResolver;
import com.red_escuela.backend.billing.configuration.service.ChangeBillingConfigurationOperation;
import com.red_escuela.backend.billing.configuration.service.DirectConfigurationPublisher;
import com.red_escuela.backend.billing.dto.CreateProgramCohortRequest;
import com.red_escuela.backend.academicstructure.domain.CohortIntake;
import com.red_escuela.backend.academicstructure.api.NewProgramCohort;
import com.red_escuela.backend.academicstructure.api.ProgramCohortView;
import com.red_escuela.backend.billing.entity.ProgramYearBillingTemplate;
import com.red_escuela.backend.billing.operation.BillingOperationPipeline;
import com.red_escuela.backend.academicstructure.api.ProgramCohortRecorder;
import com.red_escuela.backend.billing.service.ProgramYearBillingTemplateService;
import com.red_escuela.backend.identity.api.CohortResponsibleAssigner;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.shared.domain.Percentage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;

@Service
public class CreateProgramCohortTransaction {
    private static final String INITIAL_VERSION_REASON = "Descuento de ingreso inicial de la cohorte";
    private static final String PROPOSAL_REASON = "Descuento de ingreso solicitado al crear la cohorte";

    private final ProgramCohortRecorder programCohortRecorder;
    private final ProgramYearBillingTemplateService templateService;
    private final CurrentActorFinder currentActorFinder;
    private final DirectConfigurationPublisher publisher;
    private final BillingOperationPipeline pipeline;
    private final ChangeBillingConfigurationOperation operation;
    private final BillingActorResolver actorResolver;
    private final Clock clock;
    private final CohortResponsibleAssigner cohortResponsibleAssigner;

    public CreateProgramCohortTransaction(ProgramCohortRecorder programCohortRecorder, ProgramYearBillingTemplateService templateService,
                                          CurrentActorFinder currentActorFinder, DirectConfigurationPublisher publisher, BillingOperationPipeline pipeline,
                                          ChangeBillingConfigurationOperation operation, BillingActorResolver actorResolver, Clock clock,
                                          CohortResponsibleAssigner cohortResponsibleAssigner) {
        this.pipeline = pipeline;
        this.operation = operation;
        this.actorResolver = actorResolver;
        this.publisher = publisher;
        this.clock = clock;
        this.cohortResponsibleAssigner = cohortResponsibleAssigner;
        this.programCohortRecorder = programCohortRecorder;
        this.templateService = templateService;
        this.currentActorFinder = currentActorFinder;
    }

    @Transactional
    public ProgramCohortView create(Long templateId, CreateProgramCohortRequest request) {
        ProgramYearBillingTemplate template = templateService.findOrThrow(templateId);
        Long actorId = currentActorFinder.currentPersonId();

        ProgramCohortView saved = programCohortRecorder.openCohort(new NewProgramCohort(template.getId(), template.programId(), template.termId(),
                request.intake(), request.admissionStart(), request.admissionEnd(), request.cursadaStart(), actorId));
        cohortResponsibleAssigner.assign(saved.id(), request.responsiblePreceptorIds(), actorId);
        Percentage defaultDiscount = Percentage.ofFraction(request.intake() == CohortIntake.SECOND ? new BigDecimal("0.5") : BigDecimal.ZERO);
        Percentage requested = request.entryFeeDiscountPercent() != null ? request.entryFeeDiscountPercent() : defaultDiscount;
        LocalDate today = LocalDate.now(clock);
        ConfigurationTopic topic = ConfigurationTopic.ofCohortEntry(saved.id());
        boolean proposalRequired = !requested.equals(defaultDiscount) && !actorResolver.currentActorAppliesPricingAndConfigurationWithoutApproval();
        Percentage published = proposalRequired ? defaultDiscount : requested;
        if (published.points().signum() > 0) {
            publisher.publishVersion(topic, new CohortEntryDiscount(published), today, INITIAL_VERSION_REASON, actorId);
        }
        if (proposalRequired) {
            pipeline.runOperation(operation, new ChangeBillingConfigurationCommand(topic, new CohortEntryDiscount(requested), today, PROPOSAL_REASON, actorId, false));
        }
        return saved;
    }
}
