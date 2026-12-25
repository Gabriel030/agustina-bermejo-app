/**
 * <b>Qué es</b>: conjuntos de reglas de notas y su evaluador puro; deciden la condición de un alumno y su nota final a partir de las notas que reciben.
 *
 * <p><b>Expone</b>: nada fuera del módulo. Lo usan los especialistas y casos de uso de {@code evaluation}.
 *
 * <p><b>No hacer</b>: depender de Spring, de {@code jakarta.persistence} o de un repositorio; leer el reloj; guardar nada.
 *
 * <p><b>Ejemplo</b>: {@code RuleSetEvaluator}.
 */
package com.red_escuela.backend.evaluation.rules;
