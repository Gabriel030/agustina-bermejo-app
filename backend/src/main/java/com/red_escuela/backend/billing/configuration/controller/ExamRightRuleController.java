package com.red_escuela.backend.billing.configuration.controller;

import com.red_escuela.backend.shared.permission.RequiresPermission;
import com.red_escuela.backend.billing.configuration.domain.ConfigurationScope;
import com.red_escuela.backend.billing.configuration.domain.ConfigurationTopic;
import com.red_escuela.backend.billing.configuration.domain.ConfigurationVersion;
import com.red_escuela.backend.billing.configuration.dto.ChangeExamRightRuleRequest;
import com.red_escuela.backend.billing.configuration.dto.ExamRightRuleVersionResponse;
import com.red_escuela.backend.billing.configuration.dto.ConfigurationChangePendingAuthorizationResponse;
import com.red_escuela.backend.billing.configuration.dto.ConfigurationChangeValidationResponse;
import com.red_escuela.backend.billing.configuration.usecase.FindConfigurationVersionAuthorNamesUseCase;
import com.red_escuela.backend.billing.configuration.usecase.ListConfigurationVersionHistoryUseCase;
import com.red_escuela.backend.billing.configuration.usecase.ProposeBillingConfigurationChangeUseCase;
import com.red_escuela.backend.billing.configuration.usecase.ValidateBillingConfigurationChangeUseCase;
import com.red_escuela.backend.billing.operation.BillingOperationOutcome;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.RequiresModule;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequiresModule(RequiresModule.BILLING)
@RequestMapping("/billing-configuration/EXAM_RIGHT/topics/EXAM_RIGHT")
public class ExamRightRuleController {
    private static final ConfigurationTopic TOPIC = ConfigurationTopic.ofGlobal(ConfigurationScope.EXAM_RIGHT);

    private final ProposeBillingConfigurationChangeUseCase proposeChangeUseCase;
    private final ValidateBillingConfigurationChangeUseCase validateChangeUseCase;
    private final ListConfigurationVersionHistoryUseCase listVersionHistoryUseCase;
    private final FindConfigurationVersionAuthorNamesUseCase findAuthorNamesUseCase;

    public ExamRightRuleController(ProposeBillingConfigurationChangeUseCase proposeChangeUseCase,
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
    @RequiresPermission(code = "billing.propose_price_change")
    public ResponseEntity<?> proposeOrPublishChange(@Valid @RequestBody ChangeExamRightRuleRequest request) {
        BillingOperationOutcome<ConfigurationVersion> outcome = proposeChangeUseCase.proposeChange(TOPIC, request.values().toRule(),
                request.effectiveFrom(), request.changeReason());
        return switch (outcome) {
            case BillingOperationOutcome.Processed<ConfigurationVersion> processed ->
                    ResponseEntity.status(HttpStatus.CREATED).body(ExamRightRuleVersionResponse.from(processed.result(),
                            findAuthorNamesUseCase.findAuthorNamesOf(List.of(processed.result()))));
            case BillingOperationOutcome.AwaitingAuthorization<ConfigurationVersion> awaiting ->
                    ResponseEntity.status(HttpStatus.ACCEPTED).body(new ConfigurationChangePendingAuthorizationResponse(awaiting.authorizationRequestId()));
        };
    }

    @PostMapping("/validation")
    @RequiresPermission(code = "billing.preview_price_change")
    public ConfigurationChangeValidationResponse validateChange(@Valid @RequestBody ChangeExamRightRuleRequest request) {
        return new ConfigurationChangeValidationResponse(validateChangeUseCase.validateChange(TOPIC, request.values().toRule(),
                request.effectiveFrom(), request.changeReason()));
    }

    @GetMapping("/versions")
    @RequiresPermission(code = "billing.read_prices")
    public List<ExamRightRuleVersionResponse> listVersions() {
        List<ConfigurationVersion> versions = listVersionHistoryUseCase.listVersionHistory(TOPIC);
        Map<Long, String> authorNames = findAuthorNamesUseCase.findAuthorNamesOf(versions);
        return versions.stream().map(version -> ExamRightRuleVersionResponse.from(version, authorNames)).toList();
    }
}
