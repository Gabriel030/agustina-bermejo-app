/**
 * <b>Qué es</b>: módulo de novedades de versión: guarda hasta qué número de release vio cada persona del personal con cada uno de sus roles.
 *
 * <p><b>Expone</b>: nada fuera del módulo. Sus endpoints son {@code GET /me/release-notes/seen} y {@code PUT /me/release-notes/seen}.
 *
 * <p><b>No hacer</b>: aceptar la persona desde el cuerpo del request; guardar el contenido de las novedades (viaja dentro del build del frontend); bajar el número ya visto.
 *
 * <p><b>Ejemplo</b>: {@code ReleaseNotesController} llama a {@code MarkReleaseSeenUseCase}, que le pide a {@code ReleaseNoteSeenKeeper} subir el número visto de la persona autenticada en ese rol.
 */
@ApplicationModule(displayName = "Novedades de versión", allowedDependencies = {"shared", "identity :: api"})
package com.red_escuela.backend.releasenotes;

import org.springframework.modulith.ApplicationModule;
