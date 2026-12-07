/**
 * <b>Qué es</b>: los casos de uso de cobertura de preceptores: listar comisiones, cohortes y cursos sin preceptor activo y reasignarlos en lote a un preceptor activo.
 *
 * <p><b>Expone</b>: nada. Lo llama el controller del módulo.
 *
 * <p><b>No hacer</b>: llamar a repositorios; reasignar parcialmente un lote; reasignar a una persona inactiva o sin rol de preceptor.
 *
 * <p><b>Ejemplo</b>: {@code ReassignPreceptorCoverageService} implementa {@code ReassignPreceptorCoverageUseCase}.
 */
package com.red_escuela.backend.identity.usecase.preceptorcoverage;
