/**
 * <b>Qué es</b>: el alcance de datos de una persona sobre un recurso: todo, o la unión de sus vínculos (comisiones que dicta, asignaciones y coberturas de preceptor).
 *
 * <p><b>Expone</b>: {@code DataScopeResolver}, {@code DataScope}, {@code DataScopeLinks} y el puerto {@code DataScopeLinkSource} que implementa cada módulo con sus vínculos.
 *
 * <p><b>No hacer</b>: decidir por nombre de rol; leer tablas de otro módulo (cada módulo aporta sus vínculos por {@code DataScopeLinkSource}).
 *
 * <p><b>Ejemplo</b>: {@code resolver.resolveForCurrentUser("attendance.access_all_sections").coversSubjectSection(sectionId)}.
 */
package com.red_escuela.backend.shared.scope;
