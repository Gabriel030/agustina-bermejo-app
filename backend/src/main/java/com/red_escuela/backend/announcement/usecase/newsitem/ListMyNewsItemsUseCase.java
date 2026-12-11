package com.red_escuela.backend.announcement.usecase.newsitem;

import com.red_escuela.backend.announcement.dto.MyNewsItemResponse;

import java.util.List;

public interface ListMyNewsItemsUseCase {

    List<MyNewsItemResponse> listForMe();
}
