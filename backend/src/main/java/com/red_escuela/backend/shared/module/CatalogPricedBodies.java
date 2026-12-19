package com.red_escuela.backend.shared.module;

import java.util.Collection;
import org.springframework.data.domain.Page;

final class CatalogPricedBodies {

    private CatalogPricedBodies() {
    }

    static Object withoutPrices(Object body) {
        if (body instanceof CatalogPriced<?> priced) {
            return priced.withoutPrices();
        }
        if (body instanceof Page<?> page) {
            return page.map(CatalogPricedBodies::withoutPrices);
        }
        if (body instanceof Collection<?> items) {
            return items.stream().map(CatalogPricedBodies::withoutPrices).toList();
        }
        return body;
    }
}
