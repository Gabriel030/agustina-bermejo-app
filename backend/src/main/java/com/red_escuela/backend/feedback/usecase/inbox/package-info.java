/**
 * <b>Qué es</b>: los casos de uso de la bandeja del dueño en la central: listar con filtros y contadores, abrir el detalle, cambiar el estado, agregar notas internas, leer una imagen y exportar a CSV.
 *
 * <p><b>Expone</b>: nada. Lo llaman los controllers del módulo.
 *
 * <p><b>No hacer</b>: llamar a repositorios ni a otro caso de uso; escribir en el log de auditoría sin pasar por un especialista.
 *
 * <p><b>Ejemplo</b>: {@code ChangePlatformFeedbackStatusService} implementa {@code ChangePlatformFeedbackStatusUseCase}.
 */
package com.red_escuela.backend.feedback.usecase.inbox;
