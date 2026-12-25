/**
 * <b>Qué es</b>: entrada HTTP del feedback: el alta del usuario del instituto, la subida de imágenes que la central recibe de cada instancia y la bandeja del dueño bajo {@code /platform/feedback} (solo {@code PLATFORM_ADMIN}).
 *
 * <p><b>Expone</b>: nada fuera del módulo {@code feedback}.
 *
 * <p><b>No hacer</b>: decidir reglas de negocio; llamar a especialistas o repositorios; ofrecer una ruta de lectura del feedback fuera de {@code /platform/feedback}.
 *
 * <p><b>Ejemplo</b>: {@code FeedbackController}, {@code PlatformFeedbackSyncController} y {@code PlatformFeedbackController}.
 */
package com.red_escuela.backend.feedback.controller;
