/**
 * <b>Qué es</b>: las reglas puras del feedback: validación y normalización de lo que manda el usuario, validación del mensaje y de la imagen que llegan a la central espera entre reintentos de subida, validación de las notas del dueño y armado del CSV de la bandeja con neutralización de fórmulas.
 *
 * <p><b>Expone</b>: nada fuera del módulo {@code feedback}.
 *
 * <p><b>No hacer</b>: usar Spring, repositorios ni reloj; leer el disco.
 *
 * <p><b>Ejemplo</b>: {@code FeedbackSubmissionPolicy}.
 */
package com.red_escuela.backend.feedback.policy;
