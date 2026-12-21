/**
 * <b>Qué es</b>: los casos de uso de la reincorporación de un alumno libre por inasistencias y del tope de reincorporaciones por alumno y ciclo.
 *
 * <p><b>Expone</b>: nada. Lo llaman los controllers del módulo.
 *
 * <p><b>No hacer</b>: llamar a repositorios ni a otro caso de uso; recalcular la condición del alumno (eso lo hace el estado de asistencia).
 *
 * <p><b>Ejemplo</b>: {@code ReinstateEnrollmentService} implementa {@code ReinstateEnrollmentUseCase}.
 */
package com.red_escuela.backend.attendance.usecase.reinstatement;
