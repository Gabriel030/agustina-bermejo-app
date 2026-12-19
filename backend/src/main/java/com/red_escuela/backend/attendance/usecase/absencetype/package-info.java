/**
 * <b>Qué es</b>: los casos de uso del catálogo de tipos de inasistencia (alta, edición, activación) y de la asignación de un tipo a una inasistencia registrada.
 *
 * <p><b>Expone</b>: nada. Lo llaman los controllers del módulo.
 *
 * <p><b>No hacer</b>: llamar a repositorios ni a otro caso de uso; calcular el estado de asistencia (eso lo hace el lector de estado).
 *
 * <p><b>Ejemplo</b>: {@code AssignAbsenceTypeService} implementa {@code AssignAbsenceTypeUseCase}.
 */
package com.red_escuela.backend.attendance.usecase.absencetype;
