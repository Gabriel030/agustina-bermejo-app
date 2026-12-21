package com.red_escuela.backend.shared.module;

import java.util.Objects;

public sealed interface DiscountGrantOutcome {

    record Granted(Long studentDiscountId) implements DiscountGrantOutcome {
        public Granted {
            Objects.requireNonNull(studentDiscountId, "studentDiscountId");
        }
    }

    record AlreadyGranted(Long studentDiscountId) implements DiscountGrantOutcome {
        public AlreadyGranted {
            Objects.requireNonNull(studentDiscountId, "studentDiscountId");
        }
    }

    record AwaitingAuthorization(Long authorizationRequestId) implements DiscountGrantOutcome {
        public AwaitingAuthorization {
            Objects.requireNonNull(authorizationRequestId, "authorizationRequestId");
        }
    }

    record Rejected(String code, String message) implements DiscountGrantOutcome {
        public Rejected {
            Objects.requireNonNull(code, "code");
            Objects.requireNonNull(message, "message");
        }
    }
}
