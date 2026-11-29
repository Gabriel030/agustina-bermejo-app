package com.red_escuela.backend.identity.service;

import com.red_escuela.backend.identity.api.StaffTeachingAssignmentsPort;
import com.red_escuela.backend.identity.api.TeachingAssignmentView;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class StaffTeachingAssignmentsReader {
    private final List<StaffTeachingAssignmentsPort> staffTeachingAssignmentsPorts;

    public StaffTeachingAssignmentsReader(List<StaffTeachingAssignmentsPort> staffTeachingAssignmentsPorts) {
        this.staffTeachingAssignmentsPorts = staffTeachingAssignmentsPorts;
    }

    public List<TeachingAssignmentView> readActiveAssignments(Long personId) {
        return staffTeachingAssignmentsPorts.stream()
                .flatMap(port -> port.findActiveTeachingAssignments(personId).stream())
                .toList();
    }
}
