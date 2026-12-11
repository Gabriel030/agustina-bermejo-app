/**
 * <b>Qué es</b>: módulo de la vista del alumno sobre su propio recorrido (horario, asistencia, notas,
 * inscripciones a comisiones) y del buscador global de personas del personal (alumnos, postulantes y personal, cada grupo
 * solo si el usuario tiene el permiso de lectura). Compone lo que exponen los demás módulos; su única persistencia propia es el token
 * del enlace de calendario ({@code calendar_feed_token}). Es de las capas más altas: puede depender de casi todos.
 *
 * <p><b>Expone</b>: nada: no tiene {@code api} ni {@code events}.
 *
 * <p><b>No hacer</b>: acceder a repositorios o entidades de otro módulo; agregar un flujo que no sea una
 * lectura o una acción del propio alumno sobre su registro, o una lectura compuesta del buscador de personas.
 *
 * <p><b>Ejemplo</b>: {@code MeAcademicRecordController} llama a un caso de uso de {@code usecase},
 * que llama a un especialista de {@code specialist} que lee la {@code api} de {@code attendance} o {@code evaluation}.
 * Decisión de fondo: ADR 0002 y ADR 0007.
 */
@ApplicationModule(displayName = "Academic record", allowedDependencies = {"shared", "identity :: *", "academicstructure :: *", "enrollment :: *", "attendance :: *", "evaluation :: *", "billing :: *", "graduation :: *", "announcement :: *", "notification :: *"})
package com.red_escuela.backend.academicrecord;

import org.springframework.modulith.ApplicationModule;
