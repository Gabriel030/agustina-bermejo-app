package com.red_escuela.backend.enrollment.repository;

import com.red_escuela.backend.enrollment.entity.DocumentType;
import com.red_escuela.backend.enrollment.entity.StudentDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface StudentDocumentRepository extends JpaRepository<StudentDocument, Long> {
    List<StudentDocument> findByStudentId(Long studentId);

    List<StudentDocument> findByStudentIdIn(Collection<Long> studentIds);

    @Query("select d.student.id from StudentDocument d group by d.student.id having count(distinct d.type) >= :requiredTypes")
    List<Long> findStudentIdsWithAtLeast(@Param("requiredTypes") long requiredTypes);

    Optional<StudentDocument> findByStudentIdAndType(Long studentId, DocumentType type);
}
