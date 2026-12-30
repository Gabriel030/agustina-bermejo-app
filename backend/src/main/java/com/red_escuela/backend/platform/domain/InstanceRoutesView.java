package com.red_escuela.backend.platform.domain;

import java.time.LocalDateTime;

public record InstanceRoutesView(LocalDateTime from, LocalDateTime to, RouteTrafficTable table) {
}
