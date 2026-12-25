/**
 * <b>Qué es</b>: especialistas y puertos que otros módulos consultan: estado de los módulos, modo de facturación y medios de pago habilitados, y el buzón de mensajes instancia-centro.
 *
 * <p><b>Expone</b>: {@code FeatureQuery}, {@code BillingModeGate}, {@code PaymentMethodAvailability}, {@code BillingNotificationsPolicy}, {@code PlatformOutbox} (encola un mensaje para el centro dentro de la transacción del llamador), {@code PlatformMessageHandler} (extensión con la que un tipo de mensaje se registra en el centro; recibe el instituto de la credencial), {@code InstituteCredentialVerifier} (identifica al instituto por su credencial en el centro), {@code InstituteDirectory} (nombre y ambiente de los institutos registrados) y {@code PanelBinaryUploader} (sube un binario al centro con el cliente seguro del latido).
 *
 * <p><b>No hacer</b>: exponer entidades o repositorios; agregar un método que otro módulo no use.
 *
 * <p><b>Ejemplo</b>: {@code BillingModeGate} le dice a billing si el modo de facturación está encendido.
 */
@NamedInterface("api")
package com.red_escuela.backend.platform.api;

import org.springframework.modulith.NamedInterface;
