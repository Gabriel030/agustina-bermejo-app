package com.red_escuela.backend.shared.module;

import com.red_escuela.backend.shared.domain.Money;

public interface ExamRightPort {

    ExamRightQuote quote(ExamRightContext context);

    void requireIssuable(ExamRightContext context);

    void charge(ExamRightContext context, Long examBoardRegistrationId);

    Money issuedFee(Long examBoardRegistrationId);

    void release(Long examBoardRegistrationId);

    void releaseForCancelledBoard(Long examBoardRegistrationId);
}
