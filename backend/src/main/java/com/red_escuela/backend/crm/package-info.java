/**
 * <b>Qué es</b>: módulo de composición del CRM comercial. Hoy guarda los presupuestos de descuentos por categoría y
 * período con su libro de movimientos (reserva, consumo, liberación y excepciones sobre el tope).
 *
 * <p><b>Expone</b>: nada hacia otros módulos; solo endpoints bajo {@code /discount-budgets}.
 *
 * <p><b>No hacer</b>: depender de {@code billing}; calcular costos de descuentos o aplicarlos a una inscripción; enviar
 * correos o notificaciones; acceder a repositorios o entidades de otro módulo.
 *
 * <p><b>Ejemplo</b>: {@code DiscountBudgetController} llama a {@code CreateDiscountBudgetUseCase}, que usa
 * {@code DiscountBudgetCreator}, que guarda el presupuesto y registra la auditoría. Spec: épica E57, rebanada A.
 */
@ApplicationModule(displayName = "CRM", allowedDependencies = {"shared", "identity :: *"})
package com.red_escuela.backend.crm;

import org.springframework.modulith.ApplicationModule;
