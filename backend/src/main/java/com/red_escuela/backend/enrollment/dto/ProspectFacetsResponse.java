package com.red_escuela.backend.enrollment.dto;

import com.red_escuela.backend.enrollment.entity.ProspectSource;
import com.red_escuela.backend.enrollment.entity.ProspectStage;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record ProspectFacetsResponse(
        long total,
        List<StageFacet> stage,
        List<SourceFacet> source,
        List<AssigneeFacet> assignee,
        boolean assigneeTruncated,
        List<LastContactFacet> lastContact,
        List<NextTaskFacet> nextTask,
        List<DocumentationFacet> documentation) {

    public record StageFacet(ProspectStage value, long count) {
    }

    public record SourceFacet(@Schema(nullable = true) ProspectSource value, long count) {
    }

    public record AssigneeFacet(@Schema(nullable = true) Long personId, @Schema(nullable = true) String label, long count) {
    }

    public record NextTaskFacet(ProspectNextTaskBucket value, long count) {
    }

    public record DocumentationFacet(ProspectDocumentationBucket value, long count) {
    }

    public record LastContactFacet(ProspectLastContactBucket value, long count) {
    }
}
