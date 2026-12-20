package com.red_escuela.backend.enrollment.repository;

import com.red_escuela.backend.enrollment.entity.FollowUpContext;
import com.red_escuela.backend.enrollment.entity.PersonFollowUpTask;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PersonFollowUpTaskRepository extends JpaRepository<PersonFollowUpTask, Long> {

    Page<PersonFollowUpTask> findByPersonIdAndContextOrderByStatusDescDueDateAscIdAsc(Long personId, FollowUpContext context,
                                                                                    Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select task from PersonFollowUpTask task where task.id = :id")
    Optional<PersonFollowUpTask> findByIdForUpdate(@Param("id") Long id);

    @Query("select task from PersonFollowUpTask task where task.personId in :personIds and task.context = :context "
            + "and task.status = com.red_escuela.backend.enrollment.entity.FollowUpTaskStatus.OPEN order by task.dueDate asc, task.id asc")
    List<PersonFollowUpTask> findOpenTasksOf(@Param("personIds") Collection<Long> personIds, @Param("context") FollowUpContext context);
}
