package com.red_escuela.backend.releasenotes.usecase.seen;

import com.red_escuela.backend.releasenotes.domain.ReleaseNoteViewer;
import com.red_escuela.backend.releasenotes.dto.MarkReleaseSeenRequest;
import com.red_escuela.backend.releasenotes.specialist.ReleaseNoteSeenKeeper;
import com.red_escuela.backend.releasenotes.specialist.ReleaseNoteViewerResolver;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class MarkReleaseSeenService implements MarkReleaseSeenUseCase {

    private final ReleaseNoteViewerResolver releaseNoteViewerResolver;
    private final ReleaseNoteSeenKeeper releaseNoteSeenKeeper;

    public MarkReleaseSeenService(ReleaseNoteViewerResolver releaseNoteViewerResolver, ReleaseNoteSeenKeeper releaseNoteSeenKeeper) {
        this.releaseNoteViewerResolver = releaseNoteViewerResolver;
        this.releaseNoteSeenKeeper = releaseNoteSeenKeeper;
    }

    @Override
    public void markReleaseSeen(MarkReleaseSeenRequest markReleaseSeenRequest) {
        ReleaseNoteViewer releaseNoteViewer = releaseNoteViewerResolver.resolveCurrentViewerHolding(markReleaseSeenRequest.role());
        releaseNoteSeenKeeper.raiseLastSeenRelease(releaseNoteViewer, markReleaseSeenRequest.release());
    }
}
