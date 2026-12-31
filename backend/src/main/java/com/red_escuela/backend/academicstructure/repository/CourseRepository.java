package com.red_escuela.backend.academicstructure.repository;

import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.academicstructure.entity.Course;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CourseRepository extends JpaRepository<Course, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Course c where c.id = :id")
    Optional<Course> findByIdForUpdate(@Param("id") Long id);

    List<Course> findByWaitlistDeadlineOffsetDaysIsNotNull();
    List<Course> findByWaitlistDeadlineOffsetDaysIsNull();

    List<Course> findByVisibleInCatalogTrueAndIsActiveOrderByNameAscIdAsc(StatusType status);
}
