package com.red_escuela.backend.platform.model;

public class MessageRejectedException extends RuntimeException {

    private final MessageRejectionReason reason;

    public MessageRejectedException(MessageRejectionReason reason) {
        super("El centro rechazó el mensaje: " + reason);
        this.reason = reason;
    }

    public MessageRejectionReason reason() {
        return reason;
    }
}
