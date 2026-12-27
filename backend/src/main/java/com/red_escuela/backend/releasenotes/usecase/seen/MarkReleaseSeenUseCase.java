package com.red_escuela.backend.releasenotes.usecase.seen;

import com.red_escuela.backend.releasenotes.dto.MarkReleaseSeenRequest;

public interface MarkReleaseSeenUseCase {

    void markReleaseSeen(MarkReleaseSeenRequest markReleaseSeenRequest);
}
