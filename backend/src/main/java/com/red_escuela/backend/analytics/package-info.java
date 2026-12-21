/**
 * <b>Qué es</b>: módulo de composición de analítica académica, solo de lectura. Hoy entrega el riesgo de asistencia
 * (alumnos cerca del límite de ausencias o ya libres) y está protegido por el módulo {@code ANALYTICS}.
 *
 * <p><b>Expone</b>: nada hacia otros módulos; solo endpoints bajo {@code /analytics}.
 *
 * <p><b>No hacer</b>: acceder a repositorios o entidades de otro módulo; recalcular una regla que ya vive en otro módulo
 * (la regla de riesgo es de {@code attendance}); persistir etiquetas de riesgo o deserción sobre el alumno.
 *
 * <p><b>Ejemplo</b>: {@code AttendanceRiskAnalyticsController} llama a {@code ListAttendanceRiskUseCase}, que usa
 * {@code AttendanceRiskLister}, que lee con {@code AttendanceRiskReader} de {@code attendance.api}.
 * Spec: Analítica académica y de deserción, entrega R1.
 */
@ApplicationModule(displayName = "Analytics", allowedDependencies = {"shared", "identity :: *", "attendance :: api", "enrollment :: api", "billing :: api"})
package com.red_escuela.backend.analytics;

import org.springframework.modulith.ApplicationModule;
