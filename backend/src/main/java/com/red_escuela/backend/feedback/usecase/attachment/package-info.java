/**
 * <b>Qué es</b>: casos de uso de las imágenes de feedback que llegan a la central desde las instancias.
 *
 * <p><b>Expone</b>: {@code ReceiveFeedbackAttachmentUseCase}.
 *
 * <p><b>No hacer</b>: tocar repositorios o el disco directamente; aceptar el instituto desde el cuerpo o la ruta.
 *
 * <p><b>Ejemplo</b>: {@code PlatformFeedbackSyncController} le pasa la credencial y los bytes a {@code ReceiveFeedbackAttachmentService}, que identifica al instituto y le pide a {@code PlatformFeedbackAttachmentReceiver} guardar la imagen.
 */
package com.red_escuela.backend.feedback.usecase.attachment;
