/**
 * <b>Qué es</b>: vocabulario compartido de plataforma: códigos de switches, de ajustes y de medios de pago, tipo de actor del cambio y los tipos del buzón de mensajes instancia-centro (estado de la cola, motivos de rechazo, mensaje entrante y su excepción).
 *
 * <p><b>Expone</b>: enums de código y los tipos que viajan por {@code PlatformOutbox} y {@code PlatformMessageHandler}, y {@code InstituteReference} (instituto registrado, para otros módulos).
 *
 * <p><b>No hacer</b>: agregar lógica de negocio.
 *
 * <p><b>Ejemplo</b>: {@code FeatureCode}.
 */
@NamedInterface("model")
package com.red_escuela.backend.platform.model;

import org.springframework.modulith.NamedInterface;
