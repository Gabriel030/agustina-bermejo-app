package com.red_escuela.backend.identity.repository;

import com.red_escuela.backend.identity.entity.PersonPermissionExtension;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PersonPermissionExtensionRepository extends JpaRepository<PersonPermissionExtension, Long> {

    List<PersonPermissionExtension> findByPersonIdAndRevokedAtIsNull(Long personId);
}
