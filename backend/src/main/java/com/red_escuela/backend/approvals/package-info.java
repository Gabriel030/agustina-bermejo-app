/**
 * <b>Qué es</b>: módulo de composición de las aprobaciones pendientes del Director y el Subdirector, solo de lectura.
 * Suma en un único conteo lo que hoy muestran seis listados de módulos distintos.
 *
 * <p><b>Expone</b>: nada hacia otros módulos; solo {@code GET /approvals/pending-count}.
 *
 * <p><b>No hacer</b>: acceder a repositorios o entidades de otro módulo; cambiar la regla de cada pendiente (cada módulo
 * dueño del dato la decide); escribir.
 *
 * <p><b>Ejemplo</b>: {@code PendingApprovalsController} llama a {@code ReadPendingApprovalsCountUseCase}, que usa
 * {@code PendingApprovalsCounter}, que suma los contadores de {@code graduation.api}, {@code academicstructure.api},
 * {@code evaluation.api}, {@code enrollment.api} y {@code billing.api}.
 */
@ApplicationModule(displayName = "Approvals", allowedDependencies = {"shared", "platform :: api", "graduation :: api",
        "academicstructure :: api", "evaluation :: api", "enrollment :: api", "billing :: api"})
package com.red_escuela.backend.approvals;

import org.springframework.modulith.ApplicationModule;
