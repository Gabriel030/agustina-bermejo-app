package com.red_escuela.backend.attendance.specialist;

import com.red_escuela.backend.attendance.dto.AbsenceTypeResponse;
import com.red_escuela.backend.attendance.entity.AbsenceType;
import com.red_escuela.backend.attendance.exception.AbsenceTypeInUseException;
import com.red_escuela.backend.attendance.exception.AbsenceTypeNameTakenException;
import com.red_escuela.backend.attendance.exception.AbsenceTypeNotFoundException;
import com.red_escuela.backend.attendance.repository.AbsenceTypeRepository;
import com.red_escuela.backend.attendance.repository.AttendanceRepository;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class AbsenceTypeCatalog {
    private static final int WEIGHT_SCALE = 2;

    private final AbsenceTypeRepository repository;
    private final AttendanceRepository attendanceRepository;

    public AbsenceTypeCatalog(AbsenceTypeRepository repository, AttendanceRepository attendanceRepository) {
        this.repository = repository;
        this.attendanceRepository = attendanceRepository;
    }

    @Transactional(readOnly = true)
    public List<AbsenceTypeResponse> list() {
        return repository.findAllByOrderByNameAsc().stream().map(AbsenceTypeCatalog::toResponse).toList();
    }

    @Transactional
    public AbsenceTypeResponse create(String name, BigDecimal weight) {
        String cleanName = name.strip();
        if (repository.existsByNameIgnoreCase(cleanName)) {
            throw new AbsenceTypeNameTakenException(cleanName);
        }
        AbsenceType type = new AbsenceType();
        type.setName(cleanName);
        type.setWeight(weight.setScale(WEIGHT_SCALE));
        type.setCreatedAt(ApplicationTime.now());
        type.setUpdatedAt(type.getCreatedAt());
        return toResponse(repository.save(type));
    }

    @Transactional
    public AbsenceTypeResponse update(Long id, String name, BigDecimal weight) {
        AbsenceType type = find(id);
        String cleanName = name.strip();
        if (repository.existsByNameIgnoreCaseAndIdNot(cleanName, id)) {
            throw new AbsenceTypeNameTakenException(cleanName);
        }
        BigDecimal newWeight = weight.setScale(WEIGHT_SCALE);
        if (type.getWeight().compareTo(newWeight) != 0 && attendanceRepository.existsByAbsenceTypeId(id)) {
            throw new AbsenceTypeInUseException(type.getName());
        }
        type.setName(cleanName);
        type.setWeight(newWeight);
        type.setUpdatedAt(ApplicationTime.now());
        return toResponse(type);
    }

    @Transactional
    public AbsenceTypeResponse setActive(Long id, boolean active) {
        AbsenceType type = find(id);
        type.setActive(active);
        type.setUpdatedAt(ApplicationTime.now());
        return toResponse(type);
    }

    private AbsenceType find(Long id) {
        return repository.findById(id).orElseThrow(() -> new AbsenceTypeNotFoundException(id));
    }

    static AbsenceTypeResponse toResponse(AbsenceType type) {
        return new AbsenceTypeResponse(type.getId(), type.getName(), type.getWeight(),
                type.getWeight().signum() > 0, type.isActive());
    }
}
