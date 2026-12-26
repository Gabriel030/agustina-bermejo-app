package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.MessageReceiptStatus;
import com.red_escuela.backend.platform.domain.OutboundDeliveryReply;
import com.red_escuela.backend.platform.domain.OutboundMessage;
import com.red_escuela.backend.platform.domain.OutboxBatch;
import com.red_escuela.backend.platform.infrastructure.PanelHeartbeatClient;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.ResourceAccessException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class PanelOutboxSenderTest {

    private final OutboxBatchLoader batchLoader = mock(OutboxBatchLoader.class);
    private final PanelHeartbeatClient panelClient = mock(PanelHeartbeatClient.class);
    private final OutboxDeliveryRecorder deliveryRecorder = mock(OutboxDeliveryRecorder.class);
    private final PanelOutboxSender sender = new PanelOutboxSender(batchLoader, panelClient, deliveryRecorder);

    private static OutboxBatch oneMessageBatch() {
        OutboundMessage message = new OutboundMessage(UUID.randomUUID(), "FEEDBACK", 1, LocalDateTime.parse("2026-12-21T10:00:00"), "{}");
        return OutboxBatch.takingFrom(List.of(message));
    }

    @Test
    void emptyOutboxNeverCallsThePanel() {
        when(batchLoader.loadNextBatch()).thenReturn(OutboxBatch.takingFrom(List.of()));

        sender.sendDueMessages();

        verifyNoInteractions(panelClient, deliveryRecorder);
    }

    @Test
    void panelReplyIsRecordedForTheBatchThatWasSent() {
        OutboxBatch batch = oneMessageBatch();
        UUID messageId = batch.messages().get(0).messageId();
        OutboundDeliveryReply reply = new OutboundDeliveryReply(List.of(new OutboundDeliveryReply.Result(messageId, MessageReceiptStatus.ACCEPTED, null)));
        when(batchLoader.loadNextBatch()).thenReturn(batch);
        when(panelClient.sendMessages(batch)).thenReturn(reply);

        sender.sendDueMessages();

        verify(deliveryRecorder).recordDelivery(batch, reply);
    }

    @Test
    void unreachablePanelIsRecordedAsFailureAndNeverPropagates() {
        OutboxBatch batch = oneMessageBatch();
        when(batchLoader.loadNextBatch()).thenReturn(batch);
        when(panelClient.sendMessages(any())).thenThrow(new ResourceAccessException("sin red"));

        assertThatCode(sender::sendDueMessages).doesNotThrowAnyException();

        verify(deliveryRecorder).recordFailure(any(), contains("sin red"));
    }
}
