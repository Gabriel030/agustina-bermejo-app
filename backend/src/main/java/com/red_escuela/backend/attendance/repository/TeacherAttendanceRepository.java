package com.red_escuela.backend.attendance.repository;

import com.red_escuela.backend.attendance.entity.TeacherAttendance;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface TeacherAttendanceRepository extends JpaRepository<TeacherAttendance, Long> {

    Optional<TeacherAttendance> findByClassSessionIdAndInstructorId(Long classSessionId, Long instructorId);

    @EntityGraph(attributePaths = {"instructor", "instructor.person"})
    List<TeacherAttendance> findByClassSessionIdOrderByIdAsc(Long classSessionId);

    @EntityGraph(attributePaths = {"classSession"})
    @Query("select t from TeacherAttendance t where t.instructor.id = :instructorId "
            + "and t.classSession.classDate between :from and :to and t.classSession.status <> "
            + "com.red_escuela.backend.attendance.entity.ClassSessionStatus.CANCELED "
            + "order by t.classSession.classDate asc, t.id asc")
    List<TeacherAttendance> findForReport(
            @Param("instructorId") Long instructorId, @Param("from") LocalDate from, @Param("to") LocalDate to);
}
