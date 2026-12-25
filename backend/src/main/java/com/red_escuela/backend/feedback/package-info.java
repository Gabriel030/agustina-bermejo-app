/**
 * <b>Qué es</b>: módulo de feedback: recibe lo que un usuario del instituto cuenta desde cualquier pantalla, lo guarda en la instalación y lo entrega a la central por el buzón de la plataforma (texto) y por una subida aparte (imágenes); en la central guarda lo recibido y se lo muestra al {@code PLATFORM_ADMIN} en la bandeja. No tiene ninguna ruta de lectura para los roles del instituto.
 *
 * <p><b>Expone</b>: nada fuera del módulo. Sus endpoints son {@code POST /feedback} y {@code GET /me/feedback-config} (instituto), {@code PUT /platform-sync/feedback/{messageId}/attachments/{position}} (central, con la credencial del instituto) y {@code /platform/feedback/**} (central, {@code PLATFORM_ADMIN}).
 *
 * <p><b>No hacer</b>: acceder a repositorios o entidades de otro módulo; leer el feedback guardado desde el instituto; aceptar instituto o ambiente del cliente.
 *
 * <p><b>Ejemplo</b>: {@code FeedbackController} llama a {@code SubmitFeedbackUseCase}, que valida y le pide a {@code StoreFeedbackSubmissionTransaction} guardar el envío, sus imágenes y el mensaje del buzón en una sola transacción; {@code FeedbackAttachmentUploadScheduler} despierta a {@code FeedbackAttachmentUploadJob}, que sube las imágenes cuando el mensaje salió.
 */
@ApplicationModule(displayName = "Feedback", allowedDependencies = {"shared", "identity :: api", "identity :: model", "platform :: api", "platform :: model"})
package com.red_escuela.backend.feedback;

import org.springframework.modulith.ApplicationModule;
