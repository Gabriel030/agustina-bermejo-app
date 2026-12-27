package com.red_escuela.backend.billing.decision;

public record TaggedTestUse(String tag, String source, boolean disabled, boolean outsidePrTier, boolean onMethod) {
}
