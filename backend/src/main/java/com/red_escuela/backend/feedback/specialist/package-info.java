/**
 * <b>Qué es</b>: los especialistas del feedback: resolver quién envía, aplicar los topes de envío, guardar las imágenes, encolar el mensaje, subir las imágenes a la central (job, scheduler y métricas) y, en la central, recibir el mensaje {@code FEEDBACK} y las imágenes, y servir la bandeja del dueño (lista, detalle, estado, notas, imagen, exportación y su auditoría).
 *
 * <p><b>Expone</b>: nada fuera del módulo {@code feedback}.
 *
 * <p><b>No hacer</b>: depender de un caso de uso; leer entidades de otro módulo.
 *
 * <p><b>Ejemplo</b>: {@code FeedbackSubmitterResolver}, {@code FeedbackMessageHandler}, {@code PlatformFeedbackStatusChanger}.
 */
package com.red_escuela.backend.feedback.specialist;
