package com.red_escuela.backend.releasenotes.controller;

import com.red_escuela.backend.releasenotes.dto.LastSeenReleaseResponse;
import com.red_escuela.backend.releasenotes.dto.MarkReleaseSeenRequest;
import com.red_escuela.backend.releasenotes.usecase.seen.GetLastSeenReleaseUseCase;
import com.red_escuela.backend.releasenotes.usecase.seen.MarkReleaseSeenUseCase;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ReleaseNotesController {

    private final GetLastSeenReleaseUseCase getLastSeenReleaseUseCase;
    private final MarkReleaseSeenUseCase markReleaseSeenUseCase;

    public ReleaseNotesController(GetLastSeenReleaseUseCase getLastSeenReleaseUseCase, MarkReleaseSeenUseCase markReleaseSeenUseCase) {
        this.getLastSeenReleaseUseCase = getLastSeenReleaseUseCase;
        this.markReleaseSeenUseCase = markReleaseSeenUseCase;
    }

    @GetMapping("/me/release-notes/seen")
    public LastSeenReleaseResponse getLastSeenRelease(@RequestParam String role) {
        return getLastSeenReleaseUseCase.getLastSeenRelease(role);
    }

    @PutMapping("/me/release-notes/seen")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markReleaseSeen(@Valid @RequestBody MarkReleaseSeenRequest markReleaseSeenRequest) {
        markReleaseSeenUseCase.markReleaseSeen(markReleaseSeenRequest);
    }
}
