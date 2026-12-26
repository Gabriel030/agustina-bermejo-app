package com.red_escuela.backend.evaluation.rules;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class InvalidGradingRuleSetException extends BadRequestException {

    private static final String MESSAGE_FORMAT = "Conjunto de reglas inválido: %s";

    private InvalidGradingRuleSetException(String reason) {
        super(MESSAGE_FORMAT.formatted(reason));
    }

    public static InvalidGradingRuleSetException missingOtherwiseRule() {
        return new InvalidGradingRuleSetException("la última regla tiene que ser «en cualquier otro caso», sin condiciones");
    }

    public static InvalidGradingRuleSetException otherwiseRuleNotLast(String ruleName) {
        return new InvalidGradingRuleSetException(
                "la regla «%s» no tiene condiciones y solo puede ir al final, como «en cualquier otro caso»".formatted(ruleName));
    }

    public static InvalidGradingRuleSetException unknownInstance(String ruleName, String instanceLabel) {
        return new InvalidGradingRuleSetException(
                "la regla «%s» usa «%s», que la materia no tiene".formatted(ruleName, instanceLabel));
    }

    public static InvalidGradingRuleSetException outcomeNotAllowed(String ruleName, String familyLabel) {
        return new InvalidGradingRuleSetException(
                "la regla «%s» tiene un resultado que no corresponde a un conjunto %s".formatted(ruleName, familyLabel));
    }

    public static InvalidGradingRuleSetException instanceNotAllowed(String ruleName, String instanceLabel) {
        return new InvalidGradingRuleSetException(
                "la regla «%s» usa «%s», que no corresponde a un conjunto de asistencia".formatted(ruleName, instanceLabel));
    }

    public static InvalidGradingRuleSetException familyMismatch(String expectedFamilyLabel) {
        return new InvalidGradingRuleSetException("el conjunto de origen no es un conjunto %s".formatted(expectedFamilyLabel));
    }

    public static InvalidGradingRuleSetException invalidThreshold(String ruleName) {
        return new InvalidGradingRuleSetException(
                "la regla «%s» tiene un umbral que no corresponde a su tipo de condición".formatted(ruleName));
    }

    public static InvalidGradingRuleSetException missingThreshold(String thresholdName) {
        return new InvalidGradingRuleSetException("falta la nota %s en el esquema de evaluación".formatted(thresholdName));
    }

    public static InvalidGradingRuleSetException noInstances() {
        return new InvalidGradingRuleSetException("la materia no tiene parciales ni trabajos prácticos");
    }

    public static InvalidGradingRuleSetException conflictingSources() {
        return new InvalidGradingRuleSetException("se puede copiar otro conjunto o partir de la plantilla del sistema, pero no las dos cosas");
    }
}
