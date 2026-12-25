package com.red_escuela.backend.organization.repository;

import com.red_escuela.backend.organization.entity.OrgArea;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrgAreaRepository extends JpaRepository<OrgArea, Long> {

    List<OrgArea> findAllByOrderByDisplayOrderAsc();
}
