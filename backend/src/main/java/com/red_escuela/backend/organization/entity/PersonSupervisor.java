package com.red_escuela.backend.organization.entity;

import com.red_escuela.backend.organization.exception.InvalidSupervisionException;
import com.red_escuela.backend.shared.time.ApplicationTime;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "person_supervisor")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PersonSupervisor {

    @Id
    @Column(name = "person_id")
    private Long personId;

    @Column(name = "supervisor_id")
    private Long supervisorId;

    @Column(name = "assigned_by")
    private Long assignedBy;

    @Column(name = "assigned_at", nullable = false)
    private LocalDateTime assignedAt;

    public static PersonSupervisor reportingTo(Long personId, Long supervisorId, Long assignedBy) {
        if (personId.equals(supervisorId)) {
            throw InvalidSupervisionException.selfSupervision(personId);
        }
        PersonSupervisor link = new PersonSupervisor();
        link.personId = personId;
        link.supervisorId = supervisorId;
        link.assignedBy = assignedBy;
        link.assignedAt = ApplicationTime.now();
        return link;
    }

    public static PersonSupervisor withoutSupervisor(Long personId, Long assignedBy) {
        PersonSupervisor link = new PersonSupervisor();
        link.personId = personId;
        link.assignedBy = assignedBy;
        link.assignedAt = ApplicationTime.now();
        return link;
    }

    public void reportTo(Long newSupervisorId, Long assignedBy) {
        if (personId.equals(newSupervisorId)) {
            throw InvalidSupervisionException.selfSupervision(personId);
        }
        this.supervisorId = newSupervisorId;
        this.assignedBy = assignedBy;
        this.assignedAt = ApplicationTime.now();
    }

    public void dependOnTheAdministrator(Long assignedBy) {
        this.supervisorId = null;
        this.assignedBy = assignedBy;
        this.assignedAt = ApplicationTime.now();
    }
}
