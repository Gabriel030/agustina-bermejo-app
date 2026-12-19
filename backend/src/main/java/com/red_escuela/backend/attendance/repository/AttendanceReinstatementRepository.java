package com.red_escuela.backend.attendance.repository;

import com.red_escuela.backend.attendance.entity.AttendanceReinstatement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface AttendanceReinstatementRepository extends JpaRepository<AttendanceReinstatement, Long> {

    Optional<AttendanceReinstatement> findByProgramEnrollmentId(Long programEnrollmentId);

    long countByStudentIdAndCycleId(Long studentId, Long cycleId);

    @Query("select r.programEnrollmentId from AttendanceReinstatement r where r.programEnrollmentId in :ids")
    List<Long> findReinstatedEnrollmentIds(@Param("ids") Collection<Long> ids);
}
