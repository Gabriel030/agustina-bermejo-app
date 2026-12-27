/**
 * <b>Qué es</b>: regla pura de quién puede recibir una excepción por deuda.
 *
 * <p><b>Expone</b>: {@code DebtExceptionEligibilityPolicy}.
 *
 * <p><b>No hacer</b>: usar Spring, repositorios ni puertos; la deuda llega por parámetro.
 *
 * <p><b>Ejemplo</b>: {@code new DebtExceptionEligibilityPolicy().isEligible(outstandingDebt)}.
 */
package com.red_escuela.backend.graduation.debtexception.policy;
