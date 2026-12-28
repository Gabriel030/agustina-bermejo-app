package com.red_escuela.backend.platform.entity;

import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.persistence.PercentagePointsConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Getter
@Entity
@Immutable
@Table(name = "platform_instance_sample_hourly")
@IdClass(PlatformInstanceSampleHourlyId.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PlatformInstanceSampleHourly {

    @Id
    @Column(name = "institute_id")
    private Long instituteId;

    @Id
    @Column(name = "hour_start")
    private LocalDateTime hourStart;

    @Column(name = "samples")
    private int samples;

    @Column(name = "requests_total")
    private long requestsTotal;

    @Column(name = "requests_4xx")
    private long requests4xx;

    @Column(name = "requests_5xx")
    private long requests5xx;

    @Column(name = "latency_p95_ms_max")
    private Integer latencyP95MsMax;

    @Convert(converter = PercentagePointsConverter.class)
    @Column(name = "host_cpu_percent_avg")
    private Percentage hostCpuPercentAvg;

    @Column(name = "host_mem_available_bytes_min")
    private Long hostMemAvailableBytesMin;

    @Column(name = "host_disk_free_bytes_min")
    private Long hostDiskFreeBytesMin;

    @JdbcTypeCode(SqlTypes.SMALLINT)
    @Column(name = "pool_active_max")
    private Integer poolActiveMax;
}
