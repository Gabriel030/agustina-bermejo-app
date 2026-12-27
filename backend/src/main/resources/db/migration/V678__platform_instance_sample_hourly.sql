create table platform_instance_sample_hourly (
    institute_id bigint not null references platform_institute,
    hour_start timestamp(6) not null,
    samples integer not null,
    requests_total bigint not null,
    requests_4xx bigint not null,
    requests_5xx bigint not null,
    latency_p95_ms_max integer,
    host_cpu_percent_avg numeric(5,2),
    host_mem_available_bytes_min bigint,
    host_disk_free_bytes_min bigint,
    pool_active_max smallint,
    primary key (institute_id, hour_start)
);
