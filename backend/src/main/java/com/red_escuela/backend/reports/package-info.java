/**
 * <b>Qué es</b>: módulo de composición de reportes académicos, solo de lectura. Entrega el catálogo de reportes por
 * categoría, la plantilla común de exportación (logo, filtros, fecha y hora de emisión, firmantes) y la elección de
 * firmantes por tipo de reporte.
 *
 * <p><b>Expone</b>: hacia otros módulos solo el marco de exportación, por el puerto {@code ExportFrameProvider} de
 * {@code shared.export}; endpoints bajo {@code /reports}.
 *
 * <p><b>No hacer</b>: acceder a repositorios o entidades de otro módulo; leer facturación; recalcular una regla que
 * ya vive en el módulo dueño del dato.
 *
 * <p><b>Ejemplo</b>: {@code ReportSignatoryController} llama a {@code ReplaceReportSignatoriesUseCase}, que usa
 * {@code ReportSignatorySettingWriter}, que valida los firmantes con {@code ReportSignatoryReader} de
 * {@code graduation.api}. Spec: épica E51.
 */
@ApplicationModule(displayName = "Reports", allowedDependencies = {"shared", "identity :: *", "graduation :: api", "enrollment :: api", "attendance :: api"})
package com.red_escuela.backend.reports;

import org.springframework.modulith.ApplicationModule;
