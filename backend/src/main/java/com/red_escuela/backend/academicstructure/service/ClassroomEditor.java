package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.dto.ClassroomResponse;
import com.red_escuela.backend.academicstructure.dto.UpdateClassroomRequest;
import com.red_escuela.backend.academicstructure.exception.ClassroomCapacityBelowSectionsException;
import com.red_escuela.backend.academicstructure.exception.ClassroomInactiveException;
import com.red_escuela.backend.academicstructure.exception.ClassroomNameTakenException;
import com.red_escuela.backend.academicstructure.exception.ClassroomNotFoundException;
import com.red_escuela.backend.academicstructure.repository.ClassroomRepository;
import com.red_escuela.backend.shared.domain.StatusType;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ClassroomEditor {

    private final ClassroomRepository classroomRepository;
    private final ClassroomUsageReader usageReader;

    public ClassroomEditor(ClassroomRepository classroomRepository, ClassroomUsageReader usageReader) {
        this.classroomRepository = classroomRepository;
        this.usageReader = usageReader;
    }

    @Transactional
    public ClassroomResponse update(Long id, UpdateClassroomRequest request) {
        var classroom = classroomRepository.findById(id).orElseThrow(() -> new ClassroomNotFoundException(id));
        if (classroom.getStatus() != StatusType.ACTIVE) {
            throw new ClassroomInactiveException(id);
        }
        var name = request.name().trim();
        ensureNameFree(name, id);
        var usage = usageReader.readUsage(id);
        var tooBig = usage.sections().stream()
                .filter(section -> section.capacity() != null && section.capacity() > request.capacity())
                .map(ClassroomUsageReader.SectionUse::name)
                .toList();
        if (!tooBig.isEmpty()) {
            throw new ClassroomCapacityBelowSectionsException(id, request.capacity(), tooBig);
        }
        classroom.setName(name);
        classroom.setCapacity(request.capacity());
        classroomRepository.save(classroom);
        return ClassroomResponse.from(classroom, usage.sectionCount(), usage.minimumCapacity());
    }

    @Transactional
    public ClassroomResponse reactivate(Long id) {
        var classroom = classroomRepository.findById(id).orElseThrow(() -> new ClassroomNotFoundException(id));
        classroom.setStatus(StatusType.ACTIVE);
        classroomRepository.save(classroom);
        var usage = usageReader.readUsage(id);
        return ClassroomResponse.from(classroom, usage.sectionCount(), usage.minimumCapacity());
    }

    private void ensureNameFree(String name, Long ownId) {
        classroomRepository.findByName(name)
                .filter(other -> !other.getId().equals(ownId))
                .ifPresent(other -> {
                    throw new ClassroomNameTakenException(name);
                });
    }
}
