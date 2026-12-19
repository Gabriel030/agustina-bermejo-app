package com.red_escuela.backend.announcement.controller;

import com.red_escuela.backend.announcement.dto.NewsItemResponse;
import com.red_escuela.backend.announcement.dto.ReorderNewsItemsRequest;
import com.red_escuela.backend.announcement.dto.SaveNewsItemRequest;
import com.red_escuela.backend.announcement.usecase.newsitem.CreateNewsItemUseCase;
import com.red_escuela.backend.announcement.usecase.newsitem.DeleteNewsItemUseCase;
import com.red_escuela.backend.announcement.usecase.newsitem.ListNewsItemsUseCase;
import com.red_escuela.backend.announcement.usecase.newsitem.PublishNewsItemUseCase;
import com.red_escuela.backend.announcement.usecase.newsitem.ReorderNewsItemsUseCase;
import com.red_escuela.backend.announcement.usecase.newsitem.UpdateNewsItemCommand;
import com.red_escuela.backend.announcement.usecase.newsitem.UpdateNewsItemUseCase;
import com.red_escuela.backend.announcement.usecase.newsitem.WithdrawNewsItemUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class NewsItemController {

    private final CreateNewsItemUseCase createNewsItem;
    private final UpdateNewsItemUseCase updateNewsItem;
    private final PublishNewsItemUseCase publishNewsItem;
    private final WithdrawNewsItemUseCase withdrawNewsItem;
    private final DeleteNewsItemUseCase deleteNewsItem;
    private final ListNewsItemsUseCase listNewsItems;
    private final ReorderNewsItemsUseCase reorderNewsItems;

    public NewsItemController(CreateNewsItemUseCase createNewsItem, UpdateNewsItemUseCase updateNewsItem,
                              PublishNewsItemUseCase publishNewsItem, WithdrawNewsItemUseCase withdrawNewsItem,
                              DeleteNewsItemUseCase deleteNewsItem, ListNewsItemsUseCase listNewsItems,
                              ReorderNewsItemsUseCase reorderNewsItems) {
        this.createNewsItem = createNewsItem;
        this.updateNewsItem = updateNewsItem;
        this.publishNewsItem = publishNewsItem;
        this.withdrawNewsItem = withdrawNewsItem;
        this.deleteNewsItem = deleteNewsItem;
        this.listNewsItems = listNewsItems;
        this.reorderNewsItems = reorderNewsItems;
    }

    @GetMapping("/news-items")
    @RequiresPermission(code = "news.manage")
    public List<NewsItemResponse> list() {
        return listNewsItems.list();
    }

    @PostMapping("/news-items")
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresPermission(code = "news.manage")
    public NewsItemResponse create(@Valid @RequestBody SaveNewsItemRequest request) {
        return createNewsItem.create(request);
    }

    @PutMapping("/news-items/order")
    @RequiresPermission(code = "news.manage")
    public List<NewsItemResponse> reorder(@Valid @RequestBody ReorderNewsItemsRequest request) {
        return reorderNewsItems.reorder(request);
    }

    @PutMapping("/news-items/{id}")
    @RequiresPermission(code = "news.manage")
    public NewsItemResponse update(@PathVariable Long id, @Valid @RequestBody SaveNewsItemRequest request) {
        return updateNewsItem.update(new UpdateNewsItemCommand(id, request));
    }

    @PostMapping("/news-items/{id}/publish")
    @RequiresPermission(code = "news.manage")
    public NewsItemResponse publish(@PathVariable Long id) {
        return publishNewsItem.publish(id);
    }

    @PostMapping("/news-items/{id}/withdraw")
    @RequiresPermission(code = "news.manage")
    public NewsItemResponse withdraw(@PathVariable Long id) {
        return withdrawNewsItem.withdraw(id);
    }

    @DeleteMapping("/news-items/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequiresPermission(code = "news.manage")
    public void delete(@PathVariable Long id) {
        deleteNewsItem.delete(id);
    }
}
