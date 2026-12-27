package com.red_escuela.backend.billing.discount.usecase;

import com.red_escuela.backend.billing.discount.domain.CohortPromotionStatus;
import com.red_escuela.backend.billing.discount.domain.DiscountDefinitionCatalogEntry;
import com.red_escuela.backend.billing.discount.domain.DiscountDefinitionStatus;
import com.red_escuela.backend.billing.discount.domain.DiscountDefinitionType;
import com.red_escuela.backend.billing.discount.repository.DiscountDefinitionRepository;
import com.red_escuela.backend.billing.discount.service.DiscountDefinitionCatalogEntryAssembler;
import com.red_escuela.backend.shared.UseCase;

import java.util.List;

@UseCase
public class ListDiscountDefinitionsService implements ListDiscountDefinitionsUseCase {
    private final DiscountDefinitionRepository repository;
    private final DiscountDefinitionCatalogEntryAssembler assembler;

    public ListDiscountDefinitionsService(DiscountDefinitionRepository repository, DiscountDefinitionCatalogEntryAssembler assembler) {
        this.repository = repository;
        this.assembler = assembler;
    }

    @Override
    public List<DiscountDefinitionCatalogEntry> listDiscountDefinitions(DiscountDefinitionType type, DiscountDefinitionStatus status, CohortPromotionStatus cohortPromotionStatus,
                                                                           Integer lectiveYear) {
        return repository.findCatalog(type, status).stream()
                .filter(definition -> lectiveYear == null || definition.isAvailableDuringYear(lectiveYear))
                .map(assembler::assembleCatalogEntry)
                .filter(entry -> cohortPromotionStatus == null || entry.cohortPromotionStatus().filter(cohortPromotionStatus::equals).isPresent()).toList();
    }
}
