package com.red_escuela.backend.announcement.controller;

import com.red_escuela.backend.announcement.dto.MyNewsItemResponse;
import com.red_escuela.backend.announcement.usecase.newsitem.ListMyNewsItemsUseCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class MeNewsItemController {

    private final ListMyNewsItemsUseCase listMyNewsItems;

    public MeNewsItemController(ListMyNewsItemsUseCase listMyNewsItems) {
        this.listMyNewsItems = listMyNewsItems;
    }

    @GetMapping("/me/news-items")
    public List<MyNewsItemResponse> mine() {
        return listMyNewsItems.listForMe();
    }
}
