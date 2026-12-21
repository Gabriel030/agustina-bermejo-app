package com.red_escuela.backend.enrollment.repository;

import com.red_escuela.backend.enrollment.entity.FollowUpContext;
import com.red_escuela.backend.enrollment.entity.PersonContactNote;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface PersonContactNoteRepository extends JpaRepository<PersonContactNote, Long> {

    Page<PersonContactNote> findByPersonIdAndContextOrderByCreatedAtDescIdDesc(Long personId, FollowUpContext context,
                                                                               Pageable pageable);

    @Query("select note.personId, max(note.createdAt) from PersonContactNote note "
            + "where note.personId in :personIds and note.context = :context group by note.personId")
    List<Object[]> findLastContactTimes(@Param("personIds") Collection<Long> personIds, @Param("context") FollowUpContext context);
}
