/**
 * <b>Qué es</b>: módulo de feedback: recibe lo que un usuario del instituto cuenta desde cualquier pantalla y lo guarda en la instalación, sin ninguna ruta de lectura para los roles del instituto.
 *
 * <p><b>Expone</b>: nada fuera del módulo. Sus endpoints son {@code POST /feedback} y {@code GET /me/feedback-config}.
 *
 * <p><b>No hacer</b>: acceder a repositorios o entidades de otro módulo; leer el feedback guardado desde el instituto; aceptar instituto o ambiente del cliente.
 *
 * <p><b>Ejemplo</b>: {@code FeedbackController} llama a {@code SubmitFeedbackUseCase}, que valida y le pide a {@code StoreFeedbackSubmissionTransaction} guardar el envío y sus imágenes.
 */
@ApplicationModule(displayName = "Feedback", allowedDependencies = {"shared", "identity :: api", "identity :: model"})
package com.red_escuela.backend.feedback;

import org.springframework.modulith.ApplicationModule;
