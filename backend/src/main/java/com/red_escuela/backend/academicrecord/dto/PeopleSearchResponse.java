package com.red_escuela.backend.academicrecord.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record PeopleSearchResponse(
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) PeopleSearchGroupResponse<StudentSearchItemResponse> students,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) PeopleSearchGroupResponse<ProspectSearchItemResponse> prospects,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) PeopleSearchGroupResponse<StaffSearchItemResponse> staff) {
}
