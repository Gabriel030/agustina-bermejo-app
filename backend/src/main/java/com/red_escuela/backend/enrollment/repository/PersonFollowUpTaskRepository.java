package com.red_escuela.backend.enrollment.repository;

import com.red_escuela.backend.enrollment.entity.FollowUpContext;
import com.red_escuela.backend.enrollment.entity.PersonFollowUpTask;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Optional;

public interface PersonFollowUpTaskRepository extends JpaRepository<PersonFollowUpTask, Long> {

    Page<PersonFollowUpTask> findByPersonIdAndContextOrderByStatusDescDueDateAscIdAsc(Long personId, FollowUpContext context,
                                                                                    Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select task from PersonFollowUpTask task where task.id = :id")
    Optional<PersonFollowUpTask> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            select task from PersonFollowUpTask task
            where task.context = :context
              and task.status = com.red_escuela.backend.enrollment.entity.FollowUpTaskStatus.OPEN
              and task.assigneePersonId = :assigneePersonId
              and task.dueDate >= :from
              and task.dueDate <= :to
              and exists (select 1 from Student student
                          where student.person.id = task.personId and student.onboardingStatus = :onboardingStatus)
            order by task.dueDate asc, task.id asc
            """)
    Page<PersonFollowUpTask> findOpenOfAssignee(@Param("context") FollowUpContext context,
                                                @Param("assigneePersonId") Long assigneePersonId,
                                                @Param("from") LocalDate from, @Param("to") LocalDate to,
                                                @Param("onboardingStatus") StudentOnboardingStatus onboardingStatus,
                                                Pageable pageable);
}
