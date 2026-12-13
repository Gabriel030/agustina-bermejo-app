package com.red_escuela.backend.platform.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@Entity
@Table(name = "platform_institute_module")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PlatformInstituteModule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "institute_id", nullable = false)
    private Long instituteId;

    @Column(name = "code", nullable = false, length = 40)
    private String code;

    @Column(name = "enabled", nullable = false)
    private boolean enabled;

    @Column(name = "mode", length = 10)
    private String mode;

    @Column(name = "version", nullable = false)
    private long version;

    @Column(name = "reported_at", nullable = false)
    private LocalDateTime reportedAt;

    public static PlatformInstituteModule report(Long instituteId, String code, boolean enabled, String mode, long version, LocalDateTime reportedAt) {
        PlatformInstituteModule module = new PlatformInstituteModule();
        module.instituteId = instituteId;
        module.code = code;
        module.update(enabled, mode, version, reportedAt);
        return module;
    }

    public void update(boolean enabled, String mode, long version, LocalDateTime reportedAt) {
        this.enabled = enabled;
        this.mode = mode;
        this.version = version;
        this.reportedAt = reportedAt;
    }
}
