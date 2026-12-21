package com.red_escuela.backend.shared.module;

import java.util.List;

public interface DiscountCatalogPort {

    List<DiscountCatalogItem> listAvailable(DiscountBudgetCategory category);

    DiscountCostEstimate estimateCost(DiscountCostQuery query);
}
