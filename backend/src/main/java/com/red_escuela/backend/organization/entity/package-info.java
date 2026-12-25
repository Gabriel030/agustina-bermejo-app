/**
 * <b>Qué es</b>: las tablas {@code org_area}, {@code person_area} y {@code person_supervisor}: las áreas del instituto, en qué áreas actúa cada persona y de quién depende.
 *
 * <p><b>Expone</b>: nada fuera del módulo {@code organization}.
 *
 * <p><b>No hacer</b>: referenciar entidades de otro módulo: se guarda el id de la persona; leer estas tablas para decidir un acceso (lo hace el resolvedor de alcance en una rebanada posterior).
 *
 * <p><b>Ejemplo</b>: {@code PersonSupervisor}.
 */
package com.red_escuela.backend.organization.entity;
