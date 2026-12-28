/**
 * <b>Qué es</b>: las tablas {@code feedback_submission} y {@code feedback_attachment} (el feedback guardado en la instalación y sus imágenes) y {@code platform_feedback}, {@code platform_feedback_attachment} y {@code platform_feedback_note} (lo recibido en la central y las notas internas del dueño).
 *
 * <p><b>Expone</b>: nada fuera del módulo {@code feedback}.
 *
 * <p><b>No hacer</b>: referenciar entidades de otro módulo: se guarda el id de la persona.
 *
 * <p><b>Ejemplo</b>: {@code FeedbackSubmission}.
 */
package com.red_escuela.backend.feedback.entity;
