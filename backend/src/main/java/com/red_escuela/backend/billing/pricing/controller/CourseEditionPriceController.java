package com.red_escuela.backend.billing.pricing.controller;

import com.red_escuela.backend.shared.permission.RequiresPermission;
import com.red_escuela.backend.billing.operation.BillingOperationOutcome;
import com.red_escuela.backend.billing.pricing.domain.PriceVersion;
import com.red_escuela.backend.billing.pricing.dto.PriceVersionResponse;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.RequiresModule;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import com.red_escuela.backend.billing.pricing.dto.CourseEditionPriceChangeRequest;
import com.red_escuela.backend.billing.pricing.dto.CourseEditionPriceChangeResponse;
import com.red_escuela.backend.billing.pricing.dto.CourseEditionPricePreviewRequest;
import com.red_escuela.backend.billing.pricing.dto.CourseEditionPriceQuoteResponse;
import com.red_escuela.backend.billing.pricing.usecase.ChangeCourseEditionPricesUseCase;
import java.util.List;

@RestController
@RequiresModule(RequiresModule.BILLING)
public class CourseEditionPriceController {

    private final ChangeCourseEditionPricesUseCase changeCourseEditionPricesUseCase;

    public CourseEditionPriceController(ChangeCourseEditionPricesUseCase changeCourseEditionPricesUseCase) {
        this.changeCourseEditionPricesUseCase = changeCourseEditionPricesUseCase;
    }

    @PostMapping("/courses/{courseId}/edition-prices/preview")
    @RequiresPermission(code = "billing.preview_price_change")
    public List<CourseEditionPriceQuoteResponse> previewCourseEditionPrices(@PathVariable Long courseId,
                                                                           @Valid @RequestBody CourseEditionPricePreviewRequest request) {
        return changeCourseEditionPricesUseCase.previewCourseEditionPrices(courseId, request.adjustmentOrNull()).stream()
                .map(CourseEditionPriceQuoteResponse::from)
                .toList();
    }

    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @PostMapping("/courses/{courseId}/edition-prices/changes")
    @RequiresPermission(code = "billing.propose_price_change")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Created", content = @Content(schema = @Schema(implementation = CourseEditionPriceChangeResponse.class))),
            @ApiResponse(responseCode = "202", description = "Accepted", content = @Content(schema = @Schema(implementation = CourseEditionPriceChangeResponse.class)))})
    public ResponseEntity<CourseEditionPriceChangeResponse> changeCourseEditionPrices(@PathVariable Long courseId,
                                                                                      @Valid @RequestBody CourseEditionPriceChangeRequest request) {
        BillingOperationOutcome<List<PriceVersion>> outcome = changeCourseEditionPricesUseCase.changeCourseEditionPrices(courseId, request.editionIds(),
                request.adjustment(), request.changeReason());
        return switch (outcome) {
            case BillingOperationOutcome.Processed<List<PriceVersion>> processed -> ResponseEntity.status(HttpStatus.CREATED)
                    .body(new CourseEditionPriceChangeResponse(processed.result().stream().map(PriceVersionResponse::from).toList(), null));
            case BillingOperationOutcome.AwaitingAuthorization<List<PriceVersion>> awaiting -> ResponseEntity.status(HttpStatus.ACCEPTED)
                    .body(new CourseEditionPriceChangeResponse(List.of(), awaiting.authorizationRequestId()));
        };
    }
}
