package com.red_escuela.backend.academicstructure.entity;

import com.red_escuela.backend.academicstructure.domain.SyllabusReferenceKind;
import com.red_escuela.backend.academicstructure.domain.SyllabusOriginKind;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.red_escuela.backend.academicstructure.domain.SyllabusContent;
import com.red_escuela.backend.academicstructure.exception.SyllabusDraftAlreadyExistsException;
import com.red_escuela.backend.academicstructure.exception.SyllabusDraftNotFoundException;
import com.red_escuela.backend.academicstructure.exception.SyllabusUnitsWithoutTitleException;
import com.red_escuela.backend.academicstructure.exception.SyllabusVersionPublishedException;
import com.red_escuela.backend.academicstructure.exception.SyllabusWithoutPublishedVersionException;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class SyllabusTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 23, 10, 0);
    private static final Long USER = 7L;

    private static SyllabusContent fullContent() {
        return new SyllabusContent("Campo de formación específica", 2, "Alcances", "Prácticas", "Referenciales", "Entorno",
                "Perfil docente", 128, 4, List.of("Logro uno", "Logro dos"),
                List.of(new SyllabusContent.Unit("Unidad A", "Texto A", List.of("Tema 1", "Tema 2")),
                        new SyllabusContent.Unit("Unidad B", "Texto B", List.of())),
                List.of(new SyllabusContent.Reference(SyllabusReferenceKind.BASIC, "Libro básico"),
                        new SyllabusContent.Reference(SyllabusReferenceKind.COMPLEMENTARY, "Libro complementario")));
    }

    private static Syllabus syllabusWithPublishedVersion() {
        Syllabus syllabus = Syllabus.startFor(SyllabusOriginKind.SUBJECT, 1L, USER, NOW);
        syllabus.saveDraft(fullContent(), USER, NOW);
        syllabus.publishDraft(USER, NOW);
        return syllabus;
    }

    @Test
    void createDraftFromCopiesEverySectionUnitTopicAndReferenceWithNextNumber() {
        Syllabus syllabus = syllabusWithPublishedVersion();

        SyllabusVersion draft = syllabus.startDraftFromCurrent(USER, NOW);

        assertThat(draft.getVersionNumber()).isEqualTo(2);
        assertThat(draft.getStatus()).isEqualTo(SyllabusVersionStatus.DRAFT);
        assertThat(draft.content()).isEqualTo(fullContent());
    }

    @Test
    void createDraftFromTargetingAnotherSyllabusStartsAtVersionOne() {
        Syllabus source = syllabusWithPublishedVersion();
        Syllabus own = Syllabus.startFromCurrentOf(SyllabusOriginKind.SUBJECT, 2L, source.currentVersion().orElseThrow(), USER, NOW);

        assertThat(own.draft().orElseThrow().getVersionNumber()).isEqualTo(1);
        assertThat(own.draft().orElseThrow().content()).isEqualTo(fullContent());
        assertThat(own.isOwnedBy(SyllabusOriginKind.SUBJECT, 2L)).isTrue();
    }

    @Test
    void publishedVersionCannotBeEdited() {
        Syllabus syllabus = syllabusWithPublishedVersion();
        SyllabusVersion published = syllabus.currentVersion().orElseThrow();

        assertThatThrownBy(() -> published.replaceContent(SyllabusContent.empty(), USER, NOW))
                .isInstanceOf(SyllabusVersionPublishedException.class);
        assertThatThrownBy(() -> published.publish(USER, NOW)).isInstanceOf(SyllabusVersionPublishedException.class);
    }

    @Test
    void currentVersionIsThePublishedOneWithTheHighestNumberAndOlderOnesStayAsHistory() {
        Syllabus syllabus = syllabusWithPublishedVersion();
        syllabus.startDraftFromCurrent(USER, NOW);
        assertThat(syllabus.currentVersion().orElseThrow().getVersionNumber()).isEqualTo(1);

        syllabus.publishDraft(USER, NOW);

        assertThat(syllabus.currentVersion().orElseThrow().getVersionNumber()).isEqualTo(2);
        assertThat(syllabus.version(1).orElseThrow().isPublished()).isTrue();
        assertThat(syllabus.draft()).isEmpty();
    }

    @Test
    void secondDraftIsRejectedWhileOneIsOpen() {
        Syllabus syllabus = syllabusWithPublishedVersion();
        syllabus.startDraftFromCurrent(USER, NOW);

        assertThatThrownBy(() -> syllabus.startDraftFromCurrent(USER, NOW)).isInstanceOf(SyllabusDraftAlreadyExistsException.class);
    }

    @Test
    void savingDraftTwiceReplacesTheSameDraftInsteadOfOpeningAnother() {
        Syllabus syllabus = Syllabus.startFor(SyllabusOriginKind.SUBJECT, 1L, USER, NOW);
        syllabus.saveDraft(fullContent(), USER, NOW);

        syllabus.saveDraft(SyllabusContent.empty(), USER, NOW);

        assertThat(syllabus.getVersions()).hasSize(1);
        assertThat(syllabus.draft().orElseThrow().content()).isEqualTo(SyllabusContent.empty());
    }

    @Test
    void startingDraftFromCurrentWithoutPublishedVersionIsRejected() {
        Syllabus syllabus = Syllabus.startFor(SyllabusOriginKind.SUBJECT, 1L, USER, NOW);

        assertThatThrownBy(() -> syllabus.startDraftFromCurrent(USER, NOW)).isInstanceOf(SyllabusWithoutPublishedVersionException.class);
    }

    @Test
    void publishingWithoutDraftIsRejected() {
        Syllabus syllabus = syllabusWithPublishedVersion();

        assertThatThrownBy(() -> syllabus.publishDraft(USER, NOW)).isInstanceOf(SyllabusDraftNotFoundException.class);
    }

    @Test
    void draftWithBlankUnitTitleIsSavedButCannotBePublished() {
        Syllabus syllabus = Syllabus.startFor(SyllabusOriginKind.SUBJECT, 1L, USER, NOW);
        SyllabusContent untitled = new SyllabusContent(null, null, null, null, null, null, null, null, null, List.of(),
                List.of(new SyllabusContent.Unit("", "Texto", List.of()), new SyllabusContent.Unit(null, "Otro", List.of()),
                        new SyllabusContent.Unit("Con título", "Texto", List.of())), List.of());

        SyllabusVersion draft = syllabus.saveDraft(untitled, USER, NOW);

        assertThat(draft.getUnits()).extracting(SyllabusUnit::getTitle).containsExactly("", "", "Con título");
        assertThatThrownBy(() -> syllabus.publishDraft(USER, NOW)).isInstanceOfSatisfying(SyllabusUnitsWithoutTitleException.class,
                exception -> assertThat(exception.details()).containsEntry("unitsWithoutTitle", 2));
        assertThat(draft.isDraft()).isTrue();
    }

    @Test
    void ownershipBelongsOnlyToTheOriginatingHolder() {
        Syllabus syllabus = Syllabus.startFor(SyllabusOriginKind.SUBJECT, 1L, USER, NOW);

        assertThat(syllabus.isOwnedBy(SyllabusOriginKind.SUBJECT, 1L)).isTrue();
        assertThat(syllabus.isOwnedBy(SyllabusOriginKind.SUBJECT, 2L)).isFalse();
        assertThat(syllabus.isOwnedBy(SyllabusOriginKind.COURSE_SUBJECT, 1L)).isFalse();
    }

    @Test
    void discardingDraftKeepsPublishedVersionAndAllowsNewDraft() {
        Syllabus syllabus = syllabusWithPublishedVersion();
        syllabus.startDraftFromCurrent(USER, NOW);

        syllabus.discardDraft();

        assertThat(syllabus.draft()).isEmpty();
        assertThat(syllabus.currentVersion()).isPresent();
        assertThat(syllabus.getVersions()).hasSize(1);
        assertThat(syllabus.startDraftFromCurrent(USER, NOW).getVersionNumber()).isEqualTo(2);
    }

    @Test
    void discardingTheOnlyDraftLeavesSyllabusWithoutVersions() {
        Syllabus syllabus = Syllabus.startFor(SyllabusOriginKind.SUBJECT, 1L, USER, NOW);
        syllabus.saveDraft(fullContent(), USER, NOW);

        syllabus.discardDraft();

        assertThat(syllabus.hasNoVersions()).isTrue();
    }

    @Test
    void discardingWithoutDraftChangesNothing() {
        Syllabus syllabus = syllabusWithPublishedVersion();

        assertThat(syllabus.discardDraft()).isEmpty();
        assertThat(syllabus.currentVersion()).isPresent();
    }
}
