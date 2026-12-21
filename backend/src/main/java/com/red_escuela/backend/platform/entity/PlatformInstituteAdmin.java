package com.red_escuela.backend.platform.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

@Getter
@Entity
@Table(name = "platform_institute_admin")
@IdClass(PlatformInstituteAdmin.Key.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PlatformInstituteAdmin {

    @Id
    @Column(name = "institute_id", nullable = false)
    private Long instituteId;

    @Id
    @Column(name = "email", nullable = false, length = 255)
    private String email;

    @Column(name = "full_name", nullable = false, length = 300)
    private String fullName;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "reported_at", nullable = false)
    private LocalDateTime reportedAt;

    public static PlatformInstituteAdmin report(Long instituteId, String email, String fullName, boolean active, LocalDateTime reportedAt) {
        PlatformInstituteAdmin admin = new PlatformInstituteAdmin();
        admin.instituteId = instituteId;
        admin.email = email;
        admin.update(fullName, active, reportedAt);
        return admin;
    }

    public void update(String newFullName, boolean newActive, LocalDateTime at) {
        this.fullName = newFullName;
        this.active = newActive;
        this.reportedAt = at;
    }

    @EqualsAndHashCode
    public static class Key implements Serializable {
        private Long instituteId;
        private String email;
    }
}
