package com.red_escuela.backend.platform.domain;

import com.red_escuela.backend.platform.model.InboundMessage;

import java.util.List;

public record ReceiveInstituteMessagesCommand(String credential, List<InboundMessage> messages) {
}
