/**
 * <b>Qué es</b>: módulo de composición del CRM comercial. Guarda los presupuestos de descuentos por categoría y
 * período con su libro de movimientos (reserva, consumo, liberación y excepciones sobre el tope) y el seguimiento de
 * cobranza de deudores (responsable, promesas de pago y tareas).
 *
 * <p><b>Expone</b>: nada hacia otros módulos; solo endpoints bajo {@code /discount-budgets} y {@code /collection-cases}. Todos responden 404 cuando el administrador de la plataforma apaga el módulo {@code CRM} del instituto (interruptor compartido con los endpoints de interesados del módulo {@code enrollment}).
 *
 * <p><b>No hacer</b>: escribir en tablas de {@code billing} (de cobranza solo lee por {@code billing.api}: lista de morosos y pagos recibidos); calcular deuda, recargos o condonaciones; calcular costos de descuentos o aplicarlos a una inscripción; enviar
 * correos o notificaciones; acceder a repositorios o entidades de otro módulo.
 *
 * <p><b>Ejemplo</b>: {@code DiscountBudgetController} llama a {@code CreateDiscountBudgetUseCase}, que usa
 * {@code DiscountBudgetCreator}, que guarda el presupuesto y registra la auditoría. Spec: épica E57, rebanadas A y F.
 */
@ApplicationModule(displayName = "CRM", allowedDependencies = {"shared", "identity :: *", "billing :: api", "enrollment :: api"})
package com.red_escuela.backend.crm;

import org.springframework.modulith.ApplicationModule;
