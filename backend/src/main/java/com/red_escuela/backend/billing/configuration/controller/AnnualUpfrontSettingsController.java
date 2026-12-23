package com.red_escuela.backend.billing.configuration.controller;

import com.red_escuela.backend.billing.configuration.domain.ConfigurationTopic;
import com.red_escuela.backend.billing.configuration.domain.ConfigurationVersion;
import com.red_escuela.backend.billing.configuration.dto.AnnualUpfrontSettingsVersionResponse;
import com.red_escuela.backend.billing.configuration.dto.ChangeAnnualUpfrontSettingsRequest;
import com.red_escuela.backend.billing.configuration.dto.ConfigurationChangePendingAuthorizationResponse;
import com.red_escuela.backend.billing.configuration.dto.ConfigurationChangeValidationResponse;
import com.red_escuela.backend.billing.configuration.usecase.FindConfigurationVersionAuthorNamesUseCase;
import com.red_escuela.backend.billing.configuration.usecase.ListConfigurationVersionHistoryUseCase;
import com.red_escuela.backend.billing.configuration.usecase.ProposeBillingConfigurationChangeUseCase;
import com.red_escuela.backend.billing.configuration.usecase.ValidateBillingConfigurationChangeUseCase;
import com.red_escuela.backend.billing.operation.BillingOperationOutcome;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.RequiresModule;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequiresModule(RequiresModule.BILLING)
@RequestMapping("/billing-configuration/ANNUAL_UPFRONT/programs/{programId}/terms/{termId}")
public class AnnualUpfrontSettingsController {

    private final ProposeBillingConfigurationChangeUseCase proposeChangeUseCase;
    private final ValidateBillingConfigurationChangeUseCase validateChangeUseCase;
    private final ListConfigurationVersionHistoryUseCase listVersionHistoryUseCase;
    private final FindConfigurationVersionAuthorNamesUseCase findAuthorNamesUseCase;

    public AnnualUpfrontSettingsController(ProposeBillingConfigurationChangeUseCase proposeChangeUseCase,
                                           ValidateBillingConfigurationChangeUseCase validateChangeUseCase,
                                           ListConfigurationVersionHistoryUseCase listVersionHistoryUseCase,
                                           FindConfigurationVersionAuthorNamesUseCase findAuthorNamesUseCase) {
        this.proposeChangeUseCase = proposeChangeUseCase;
        this.validateChangeUseCase = validateChangeUseCase;
        this.listVersionHistoryUseCase = listVersionHistoryUseCase;
        this.findAuthorNamesUseCase = findAuthorNamesUseCase;
    }

    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @PostMapping("/changes")
    @RequiresPermission(code = "billing.manage_year_billing_template")
    public ResponseEntity<?> proposeOrPublishChange(@PathVariable Long programId, @PathVariable Long termId,
                                                    @Valid @RequestBody ChangeAnnualUpfrontSettingsRequest request) {
        ConfigurationTopic topic = ConfigurationTopic.ofAnnualUpfront(programId, termId);
        BillingOperationOutcome<ConfigurationVersion> outcome = proposeChangeUseCase.proposeChange(topic, request.values().toSettings(),
                request.effectiveFrom(), request.changeReason());
        return switch (outcome) {
            case BillingOperationOutcome.Processed<ConfigurationVersion> processed ->
                    ResponseEntity.status(HttpStatus.CREATED).body(AnnualUpfrontSettingsVersionResponse.from(processed.result(),
                            findAuthorNamesUseCase.findAuthorNamesOf(List.of(processed.result()))));
            case BillingOperationOutcome.AwaitingAuthorization<ConfigurationVersion> awaiting ->
                    ResponseEntity.status(HttpStatus.ACCEPTED).body(new ConfigurationChangePendingAuthorizationResponse(awaiting.authorizationRequestId()));
        };
    }

    @PostMapping("/validation")
    @RequiresPermission(code = "billing.manage_year_billing_template")
    public ConfigurationChangeValidationResponse validateChange(@PathVariable Long programId, @PathVariable Long termId,
                                                                @Valid @RequestBody ChangeAnnualUpfrontSettingsRequest request) {
        ConfigurationTopic topic = ConfigurationTopic.ofAnnualUpfront(programId, termId);
        return new ConfigurationChangeValidationResponse(validateChangeUseCase.validateChange(topic, request.values().toSettings(),
                request.effectiveFrom(), request.changeReason()));
    }

    @GetMapping("/versions")
    @RequiresPermission(code = "billing.read_year_billing_templates")
    public List<AnnualUpfrontSettingsVersionResponse> listVersions(@PathVariable Long programId, @PathVariable Long termId) {
        List<ConfigurationVersion> versions = listVersionHistoryUseCase.listVersionHistory(ConfigurationTopic.ofAnnualUpfront(programId, termId));
        Map<Long, String> authorNames = findAuthorNamesUseCase.findAuthorNamesOf(versions);
        return versions.stream().map(version -> AnnualUpfrontSettingsVersionResponse.from(version, authorNames)).toList();
    }
}
