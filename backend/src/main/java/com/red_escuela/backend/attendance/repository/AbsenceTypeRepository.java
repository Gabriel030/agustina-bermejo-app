package com.red_escuela.backend.attendance.repository;

import com.red_escuela.backend.attendance.entity.AbsenceType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AbsenceTypeRepository extends JpaRepository<AbsenceType, Long> {

    List<AbsenceType> findAllByOrderByNameAsc();

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}
