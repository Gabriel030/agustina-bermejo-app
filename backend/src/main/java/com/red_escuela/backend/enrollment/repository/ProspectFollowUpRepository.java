package com.red_escuela.backend.enrollment.repository;

import com.red_escuela.backend.enrollment.entity.ProspectFollowUp;
import com.red_escuela.backend.enrollment.entity.ProspectSource;
import com.red_escuela.backend.enrollment.entity.ProspectStage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface ProspectFollowUpRepository extends JpaRepository<ProspectFollowUp, Long> {

    List<ProspectFollowUp> findByStudentIdIn(Collection<Long> studentIds);

    @Query("""
            select followUp.studentId from ProspectFollowUp followUp
            where (:stage is null or followUp.stage = :stage)
              and (:source is null or followUp.source = :source)
              and (:assignedPersonId is null or followUp.assignedPersonId = :assignedPersonId)
            """)
    List<Long> findStudentIdsMatching(@Param("stage") ProspectStage stage, @Param("source") ProspectSource source,
                                      @Param("assignedPersonId") Long assignedPersonId);
}
