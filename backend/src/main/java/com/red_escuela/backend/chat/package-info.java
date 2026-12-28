/**
 * <b>Qué es</b>: módulo de chat interno entre personas del instituto: conversaciones directas, mensajes con número creciente por conversación, clave de idempotencia por mensaje, leído y no leído, y revisión de una conversación ajena con motivo registrado. Se prende y apaga por instituto con {@code FeatureCode.CHAT}.
 *
 * <p><b>Expone</b>: nada fuera del módulo. Sus endpoints cuelgan de {@code /conversations} y responden como inexistentes con el módulo apagado.
 *
 * <p><b>No hacer</b>: acceder a repositorios o entidades de otro módulo; tomar al autor de un mensaje del cuerpo del pedido; devolver el texto de una conversación a quien no participa sin dejar el motivo registrado; borrar mensajes al apagar el módulo.
 *
 * <p><b>Ejemplo</b>: {@code ChatController} llama a {@code SendMessageUseCase}, que le pide a {@code SendMessageTransaction} numerar y guardar el mensaje sin duplicarlo si la clave ya existe.
 */
@ApplicationModule(displayName = "Chat", allowedDependencies = {"shared", "identity :: api", "identity :: model",
        "academicstructure :: api", "academicstructure :: model", "enrollment :: api", "enrollment :: model"})
package com.red_escuela.backend.chat;

import org.springframework.modulith.ApplicationModule;
