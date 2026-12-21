package com.red_escuela.backend.identity.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "user_ui_state")
@IdClass(UserUiStateId.class)
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class UserUiState {

    @Id
    @Column(name = "person_id")
    private Long personId;

    @Id
    @Column(name = "key", length = 64)
    private String key;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "value", nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> value;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
