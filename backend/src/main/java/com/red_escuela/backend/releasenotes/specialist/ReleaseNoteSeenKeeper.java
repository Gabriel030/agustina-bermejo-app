package com.red_escuela.backend.releasenotes.specialist;

import com.red_escuela.backend.releasenotes.domain.ReleaseNoteViewer;
import com.red_escuela.backend.releasenotes.entity.StaffReleaseNoteSeen;
import com.red_escuela.backend.releasenotes.entity.StaffReleaseNoteSeenKey;
import com.red_escuela.backend.releasenotes.repository.StaffReleaseNoteSeenRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

@Component
public class ReleaseNoteSeenKeeper {

    private final StaffReleaseNoteSeenRepository staffReleaseNoteSeenRepository;
    private final Clock clock;

    public ReleaseNoteSeenKeeper(StaffReleaseNoteSeenRepository staffReleaseNoteSeenRepository, Clock clock) {
        this.staffReleaseNoteSeenRepository = staffReleaseNoteSeenRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Optional<Integer> findLastSeenRelease(ReleaseNoteViewer releaseNoteViewer) {
        StaffReleaseNoteSeenKey key = new StaffReleaseNoteSeenKey(releaseNoteViewer.personId(), releaseNoteViewer.role());
        return staffReleaseNoteSeenRepository.findById(key).map(StaffReleaseNoteSeen::getLastSeenRelease);
    }

    @Transactional
    public void raiseLastSeenRelease(ReleaseNoteViewer releaseNoteViewer, int release) {
        staffReleaseNoteSeenRepository.raiseLastSeenRelease(releaseNoteViewer.personId(), releaseNoteViewer.role(), release, Instant.now(clock));
    }
}
