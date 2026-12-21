package com.red_escuela.backend.crm.collection.dto;

import com.red_escuela.backend.crm.collection.domain.CollectionPromiseState;
import com.red_escuela.backend.crm.collection.domain.LastContactBucket;
import com.red_escuela.backend.crm.collection.domain.NextTaskBucket;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record CollectionCaseFacetsResponse(long total, List<CollectionPromiseFacet> promises, List<CollectionAssigneeFacet> assignees,
                                           List<CollectionLastContactFacet> lastContact, List<CollectionNextTaskFacet> nextTask) {

    public record CollectionPromiseFacet(CollectionPromiseState value, long count) {
    }

    public record CollectionAssigneeFacet(@Schema(nullable = true, requiredMode = Schema.RequiredMode.REQUIRED) Long personId, String name, long count) {
    }

    public record CollectionLastContactFacet(LastContactBucket value, long count) {
    }

    public record CollectionNextTaskFacet(NextTaskBucket value, long count) {
    }
}
