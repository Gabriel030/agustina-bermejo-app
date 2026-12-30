/**
 * <b>Qué es</b>: lectura de campañas comerciales para otros módulos.
 *
 * <p><b>Expone</b>: {@code CampaignAudienceFinder}, que devuelve los interesados alcanzados por una campaña vigente (atribuidos por el canal de comunicación).
 *
 * <p><b>No hacer</b>: exponer entidades o repositorios; escribir atribuciones; calcular importes.
 *
 * <p><b>Ejemplo</b>: {@code PromotionSegmentStrategy} de notificaciones le pide a {@code CampaignAudienceFinder} los interesados de una campaña para armar un envío masivo.
 */
@NamedInterface("api")
package com.red_escuela.backend.crm.campaign.api;

import org.springframework.modulith.NamedInterface;
