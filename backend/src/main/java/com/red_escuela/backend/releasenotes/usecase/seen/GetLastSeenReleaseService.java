package com.red_escuela.backend.releasenotes.usecase.seen;

import com.red_escuela.backend.releasenotes.domain.ReleaseNoteViewer;
import com.red_escuela.backend.releasenotes.dto.LastSeenReleaseResponse;
import com.red_escuela.backend.releasenotes.specialist.ReleaseNoteSeenKeeper;
import com.red_escuela.backend.releasenotes.specialist.ReleaseNoteViewerResolver;
import com.red_escuela.backend.shared.UseCase;

import java.util.Optional;

@UseCase
public class GetLastSeenReleaseService implements GetLastSeenReleaseUseCase {

    private final ReleaseNoteViewerResolver releaseNoteViewerResolver;
    private final ReleaseNoteSeenKeeper releaseNoteSeenKeeper;

    public GetLastSeenReleaseService(ReleaseNoteViewerResolver releaseNoteViewerResolver, ReleaseNoteSeenKeeper releaseNoteSeenKeeper) {
        this.releaseNoteViewerResolver = releaseNoteViewerResolver;
        this.releaseNoteSeenKeeper = releaseNoteSeenKeeper;
    }

    @Override
    public LastSeenReleaseResponse getLastSeenRelease(String role) {
        ReleaseNoteViewer releaseNoteViewer = releaseNoteViewerResolver.resolveCurrentViewerHolding(role);
        Optional<Integer> lastSeenRelease = releaseNoteSeenKeeper.findLastSeenRelease(releaseNoteViewer);
        return LastSeenReleaseResponse.of(lastSeenRelease);
    }
}
