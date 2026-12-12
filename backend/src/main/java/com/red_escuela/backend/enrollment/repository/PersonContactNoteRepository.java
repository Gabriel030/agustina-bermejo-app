package com.red_escuela.backend.enrollment.repository;

import com.red_escuela.backend.enrollment.entity.FollowUpContext;
import com.red_escuela.backend.enrollment.entity.PersonContactNote;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PersonContactNoteRepository extends JpaRepository<PersonContactNote, Long> {

    Page<PersonContactNote> findByPersonIdAndContextOrderByCreatedAtDescIdDesc(Long personId, FollowUpContext context,
                                                                               Pageable pageable);
}
