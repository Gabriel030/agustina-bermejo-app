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

    boolean existsByStudentIdAndStageIn(Long studentId, Collection<ProspectStage> stages);

    @Query("select followUp.studentId from ProspectFollowUp followUp where followUp.stage in :stages")
    List<Long> findStudentIdsByStageIn(@Param("stages") Collection<ProspectStage> stages);

    List<ProspectFollowUp> findByStudentIdIn(Collection<Long> studentIds);

    @Query("""
            select followUp.studentId from ProspectFollowUp followUp
            where (:stage is null or followUp.stage = :stage)
              and (:source is null or followUp.source = :source)
              and (:assignedPersonId is null or followUp.assignedPersonId = :assignedPersonId)
            """)
    List<Long> findStudentIdsMatching(@Param("stage") ProspectStage stage, @Param("source") ProspectSource source,
                                      @Param("assignedPersonId") Long assignedPersonId);

    String FUNNEL = """
             from student s left join prospect_follow_up f on f.student_id = s.id
             where (s.onboarding_status = 'PROSPECTO' or f.stage in ('APPLICATION_SUBMITTED', 'ENROLLED'))
            """;

    interface LabelCount {
        String getLabel();

        Long getTotal();
    }

    @Query(value = "select coalesce(f.stage, 'NEW') as label, count(*) as total" + FUNNEL + " group by 1", nativeQuery = true)
    List<LabelCount> countByStage();

    @Query(value = "select f.source as label, count(*) as total" + FUNNEL + " group by 1", nativeQuery = true)
    List<LabelCount> countBySource();

    @Query(value = "select cast(f.assigned_person_id as varchar) as label, count(*) as total" + FUNNEL
            + " and f.assigned_person_id is not null group by f.assigned_person_id", nativeQuery = true)
    List<LabelCount> countByAssignee();

    @Query(value = "select 'UNASSIGNED' as label, count(*) as total" + FUNNEL
            + " and f.assigned_person_id is null and coalesce(f.stage, 'NEW') not in ('ENROLLED', 'LOST')", nativeQuery = true)
    LabelCount countUnassigned();

    @Query(value = "select 'NOT_CONTACTED' as label, count(*) as total" + FUNNEL
            + " and coalesce(f.stage, 'NEW') not in ('ENROLLED', 'LOST') and s.registered_at < :cutoff"
            + " and not exists (select 1 from person_contact_note n where n.person_id = s.person_id and n.context = 'ADMISSION')",
            nativeQuery = true)
    LabelCount countNotContactedSince(@Param("cutoff") java.time.LocalDateTime cutoff);

    @Query(value = "select to_char(date_trunc('month', s.registered_at), 'YYYY-MM') as label, count(*) as total" + FUNNEL
            + " and s.registered_at >= :since group by 1", nativeQuery = true)
    List<LabelCount> countRegisteredByMonthSince(@Param("since") java.time.LocalDateTime since);

    @Query(value = "select f.loss_reason as label, count(*) as total" + FUNNEL + " and f.stage = 'LOST' group by 1", nativeQuery = true)
    List<LabelCount> countByLossReason();

    @Query(value = """
            select avg(extract(epoch from (first_contact.first_at - s.registered_at)) / 3600.0)
            from student s left join prospect_follow_up f on f.student_id = s.id
            join lateral (select min(n.created_at) as first_at from person_contact_note n
                          where n.person_id = s.person_id and n.context = 'ADMISSION') first_contact on true
            where (s.onboarding_status = 'PROSPECTO' or f.stage in ('APPLICATION_SUBMITTED', 'ENROLLED'))
              and first_contact.first_at >= s.registered_at
            """, nativeQuery = true)
    Double averageHoursToFirstContact();
}
