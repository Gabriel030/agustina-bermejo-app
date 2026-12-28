package com.red_escuela.backend.platform.dto;

import com.red_escuela.backend.platform.domain.InboundMessageResult;

import java.util.List;

public record InstituteMessagesResponse(List<InboundMessageResultResponse> results) {

    public static InstituteMessagesResponse of(List<InboundMessageResult> results) {
        return new InstituteMessagesResponse(results.stream().map(InboundMessageResultResponse::of).toList());
    }
}
