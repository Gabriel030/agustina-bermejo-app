/**
 * <b>Qué es</b>: módulo de primeros pasos del instituto: dice qué pasos de la configuración inicial ya están hechos.
 *
 * <p><b>Expone</b>: nada fuera del módulo. Su endpoint es {@code GET /onboarding/setup-status}.
 *
 * <p><b>No hacer</b>: acceder a repositorios o entidades de otro módulo; crear datos o cambiar las reglas de los otros módulos.
 *
 * <p><b>Ejemplo</b>: {@code SetupStatusController} llama a {@code GetSetupStatusUseCase}, que arma la respuesta con la {@code api} de los demás módulos.
 */
@ApplicationModule(displayName = "Onboarding", allowedDependencies = {"shared", "identity :: api", "academicstructure :: api", "dataimport :: api"})
package com.red_escuela.backend.onboarding;

import org.springframework.modulith.ApplicationModule;
