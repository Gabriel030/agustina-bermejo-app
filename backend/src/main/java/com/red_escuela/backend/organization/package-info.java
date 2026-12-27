/**
 * <b>Qué es</b>: módulo del organigrama: las áreas del instituto (Carreras y Cursos), en qué áreas actúa cada persona y de quién depende cada una («a cargo de»).
 *
 * <p><b>Expone</b>: nada fuera del módulo por ahora. Esta primera etapa solo agrega las tablas y las reglas de supervisión; ningún acceso las lee todavía.
 *
 * <p><b>No hacer</b>: acceder a repositorios o entidades de otro módulo (se guarda el id de la persona); decidir un permiso por el nombre de un rol; filtrar datos de otros módulos sin pasar por la pieza única de alcance.
 *
 * <p><b>Ejemplo</b>: {@code SupervisorAssigner} valida que no haya ciclos ni más de cuatro niveles y guarda la fila de {@code person_supervisor}.
 */
@ApplicationModule(displayName = "Organización", allowedDependencies = {"shared"})
package com.red_escuela.backend.organization;

import org.springframework.modulith.ApplicationModule;
