package com.red_escuela.backend.identity.repository;

import com.red_escuela.backend.identity.entity.UserUiState;
import com.red_escuela.backend.identity.entity.UserUiStateId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserUiStateRepository extends JpaRepository<UserUiState, UserUiStateId> {
}
