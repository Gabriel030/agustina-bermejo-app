/**
 * <b>Qué es</b>: el alcance por comisiones de quien consulta asistencia: sin el permiso de alcance total, solo ve las comisiones donde tiene un vínculo.
 *
 * <p><b>Expone</b>: {@code FindScopedInstructorIdUseCase}, que devuelve el instructor al que se acota la consulta, o null si ve todas las comisiones.
 *
 * <p><b>No hacer</b>: decidir por nombre de rol; resolver el alcance sin pasar por {@code DataScopeResolver}.
 *
 * <p><b>Ejemplo</b>: {@code findScopedInstructorIdUseCase.findScopedInstructorId()}.
 */
package com.red_escuela.backend.attendance.usecase.scope;
