package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.api.StudentCohortPort;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class StudentCohortCodeReader {

    private final StudentCohortPort studentCohortPort;

    public StudentCohortCodeReader(StudentCohortPort studentCohortPort) {
        this.studentCohortPort = studentCohortPort;
    }

    public List<String> readAll() {
        return studentCohortPort.allCohortCodes();
    }
}
