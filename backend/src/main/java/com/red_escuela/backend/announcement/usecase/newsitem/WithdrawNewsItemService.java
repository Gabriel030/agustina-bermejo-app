package com.red_escuela.backend.announcement.usecase.newsitem;

import com.red_escuela.backend.announcement.dto.NewsItemResponse;
import com.red_escuela.backend.announcement.specialist.NewsItemRecorder;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class WithdrawNewsItemService implements WithdrawNewsItemUseCase {

    private final NewsItemRecorder newsItemRecorder;

    public WithdrawNewsItemService(NewsItemRecorder newsItemRecorder) {
        this.newsItemRecorder = newsItemRecorder;
    }

    @Override
    public NewsItemResponse withdraw(Long id) {
        return NewsItemResponse.from(newsItemRecorder.withdraw(id));
    }
}
