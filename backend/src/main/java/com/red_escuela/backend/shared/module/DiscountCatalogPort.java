package com.red_escuela.backend.shared.module;

import java.util.List;
import java.util.Optional;

public interface DiscountCatalogPort {

    List<DiscountCatalogItem> listAvailable(DiscountBudgetCategory category);

    DiscountCostEstimate estimateCost(DiscountCostQuery query);

    Optional<DiscountDefinitionSummary> findDefinition(Long discountDefinitionId);
}
