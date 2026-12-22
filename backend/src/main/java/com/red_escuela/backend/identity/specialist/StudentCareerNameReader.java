package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.api.StudentCareerPort;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class StudentCareerNameReader {

    private final StudentCareerPort studentCareerPort;

    public StudentCareerNameReader(StudentCareerPort studentCareerPort) {
        this.studentCareerPort = studentCareerPort;
    }

    public List<String> readAll() {
        return studentCareerPort.allCareerNames();
    }
}
