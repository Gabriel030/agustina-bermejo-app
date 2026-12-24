package com.red_escuela.backend.releasenotes.usecase.seen;

import com.red_escuela.backend.releasenotes.dto.LastSeenReleaseResponse;

public interface GetLastSeenReleaseUseCase {

    LastSeenReleaseResponse getLastSeenRelease(String role);
}
