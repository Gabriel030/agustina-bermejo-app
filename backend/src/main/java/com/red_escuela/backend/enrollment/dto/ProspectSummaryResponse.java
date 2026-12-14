package com.red_escuela.backend.enrollment.dto;

import com.red_escuela.backend.enrollment.entity.ProspectLossReason;
import com.red_escuela.backend.enrollment.entity.ProspectSource;
import com.red_escuela.backend.enrollment.entity.ProspectStage;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record ProspectSummaryResponse(
        long total,
        List<StageCount> byStage,
        List<SourceCount> bySource,
        List<AssigneeCount> byAssignee,
        long unassigned,
        long notContactedOverThreeDays,
        List<MonthCount> registeredByMonth,
        List<LossReasonCount> lossReasons,
        @Schema(nullable = true) Double averageHoursToFirstContact) {

    public record StageCount(ProspectStage stage, long total) {
    }

    public record SourceCount(@Schema(nullable = true) ProspectSource source, long total) {
    }

    public record AssigneeCount(Long personId, @Schema(nullable = true) String personName, long total) {
    }

    public record MonthCount(String month, long total) {
    }

    public record LossReasonCount(ProspectLossReason reason, long total) {
    }
}
