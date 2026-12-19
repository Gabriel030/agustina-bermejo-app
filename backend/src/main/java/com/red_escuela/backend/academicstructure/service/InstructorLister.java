package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.entity.Instructor;
import com.red_escuela.backend.academicstructure.repository.InstructorRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class InstructorLister {

    private final InstructorRepository instructorRepository;

    public InstructorLister(InstructorRepository instructorRepository) {
        this.instructorRepository = instructorRepository;
    }

    public List<Instructor> listAll() {
        return instructorRepository.findAll();
    }
}
