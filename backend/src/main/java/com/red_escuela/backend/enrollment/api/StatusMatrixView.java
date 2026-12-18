package com.red_escuela.backend.enrollment.api;

import java.util.List;

public record StatusMatrixView(List<StatusMatrixSubjectView> subjects, List<StatusMatrixRowView> rows) {
}
