package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.dto.ClassroomResponse;
import com.red_escuela.backend.academicstructure.dto.CreateClassroomRequest;
import com.red_escuela.backend.academicstructure.entity.Classroom;
import com.red_escuela.backend.academicstructure.exception.ClassroomNameTakenException;
import com.red_escuela.backend.academicstructure.repository.ClassroomRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ClassroomCreator {

    private final ClassroomRepository classroomRepository;

    public ClassroomCreator(ClassroomRepository classroomRepository) {
        this.classroomRepository = classroomRepository;
    }

    @Transactional
    public ClassroomResponse create(CreateClassroomRequest request) {
        var name = request.name().trim();
        if (classroomRepository.findByName(name).isPresent()) {
            throw new ClassroomNameTakenException(name);
        }
        var classroom = new Classroom();
        classroom.setName(name);
        classroom.setCapacity(request.capacity());
        return ClassroomResponse.from(classroomRepository.save(classroom));
    }
}
