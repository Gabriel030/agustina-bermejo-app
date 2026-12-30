package com.red_escuela.backend.platform.usecase;

import com.red_escuela.backend.platform.domain.InboundMessageResult;
import com.red_escuela.backend.platform.domain.ReceiveInstituteMessagesCommand;

import java.util.List;

public interface ReceiveInstituteMessagesUseCase {

    List<InboundMessageResult> receiveInstituteMessages(ReceiveInstituteMessagesCommand command);
}
