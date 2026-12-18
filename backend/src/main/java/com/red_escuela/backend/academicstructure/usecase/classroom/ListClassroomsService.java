package com.red_escuela.backend.academicstructure.usecase.classroom;

import com.red_escuela.backend.academicstructure.dto.ClassroomResponse;
import com.red_escuela.backend.academicstructure.entity.Classroom;
import com.red_escuela.backend.academicstructure.repository.ClassroomRepository;
import com.red_escuela.backend.academicstructure.service.ClassroomUsageReader;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.domain.StatusType;

import java.util.List;

@UseCase
public class ListClassroomsService implements ListClassroomsUseCase {

    private final ClassroomRepository classroomRepository;
    private final ClassroomUsageReader usageReader;

    public ListClassroomsService(ClassroomRepository classroomRepository, ClassroomUsageReader usageReader) {
        this.classroomRepository = classroomRepository;
        this.usageReader = usageReader;
    }

    @Override
    public List<ClassroomResponse> list(boolean includeInactive) {
        List<Classroom> classrooms = includeInactive
                ? classroomRepository.findAll()
                : classroomRepository.findByStatus(StatusType.ACTIVE);
        var usage = usageReader.readUsage(classrooms.stream().map(Classroom::getId).toList());
        return classrooms.stream()
                .map(classroom -> {
                    var use = usage.getOrDefault(classroom.getId(), ClassroomUsageReader.Usage.none());
                    return ClassroomResponse.from(classroom, use.sectionCount(), use.minimumCapacity());
                })
                .toList();
    }
}
