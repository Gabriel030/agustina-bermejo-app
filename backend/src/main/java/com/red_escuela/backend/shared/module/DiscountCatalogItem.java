package com.red_escuela.backend.shared.module;

import com.red_escuela.backend.shared.pricing.OfferingReference;

import java.util.Objects;
import java.util.Optional;

public record DiscountCatalogItem(Long discountDefinitionId, String name, DiscountBudgetCategory category, Optional<DiscountTerms> terms, Optional<OfferingReference> scope,
                                  Optional<DiscountOfferKind> kind) {

    public DiscountCatalogItem {
        Objects.requireNonNull(discountDefinitionId, "discountDefinitionId");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(terms, "terms");
        Objects.requireNonNull(scope, "scope");
        Objects.requireNonNull(kind, "kind");
    }

    public boolean grantable() {
        return kind.isPresent();
    }
}
