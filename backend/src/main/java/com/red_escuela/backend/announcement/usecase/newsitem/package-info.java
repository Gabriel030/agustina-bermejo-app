/**
 * <b>Qué es</b>: el guion de cada operación sobre las novedades del Inicio: crear, editar, publicar, retirar, eliminar y listar.
 *
 * <p><b>Expone</b>: nada. Es interno del módulo.
 *
 * <p><b>No hacer</b>: llamar a otro caso de uso; abrir {@code @Transactional}; tocar repositorios.
 *
 * <p><b>Ejemplo</b>: {@code PublishNewsItemService} delega en {@code NewsItemRecorder}, que abre la transacción.
 */
package com.red_escuela.backend.announcement.usecase.newsitem;
