package com.red_escuela.backend.platform.entity;

import jakarta.persistence.Column;
import com.red_escuela.backend.platform.domain.InstituteEnvironment;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Optional;

@Getter
@Entity
@Table(name = "platform_institute")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PlatformInstitute {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "web_address", nullable = false, length = 255)
    private String webAddress;

    @Enumerated(EnumType.STRING)
    @Column(name = "environment", nullable = false, length = 10)
    private InstituteEnvironment environment;

    @Column(name = "host_label", length = 60)
    private String hostLabel;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "created_by_id", nullable = false)
    private Long createdById;

    @Column(name = "last_seen_at")
    private LocalDateTime lastSeenAt;

    @Column(name = "app_version", length = 60)
    private String appVersion;

    @Column(name = "report_interval_seconds")
    private Integer reportIntervalSeconds;

    public static PlatformInstitute register(
            String name, String webAddress, InstituteEnvironment environment, String hostLabel, LocalDateTime createdAt, Long createdById) {
        PlatformInstitute institute = new PlatformInstitute();
        institute.name = name;
        institute.webAddress = webAddress;
        institute.environment = environment;
        institute.hostLabel = hostLabel;
        institute.createdAt = createdAt;
        institute.createdById = createdById;
        return institute;
    }

    public void rename(String newName, String newWebAddress) {
        this.name = newName;
        this.webAddress = newWebAddress;
    }

    public void recordContact(String reportedAppVersion, LocalDateTime seenAt) {
        this.appVersion = reportedAppVersion;
        this.lastSeenAt = seenAt;
    }

    public void recordReportInterval(Integer intervalSeconds) {
        Optional.ofNullable(intervalSeconds).ifPresent(seconds -> this.reportIntervalSeconds = seconds);
    }
}
