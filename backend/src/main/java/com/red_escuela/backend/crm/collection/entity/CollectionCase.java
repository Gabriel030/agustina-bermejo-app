package com.red_escuela.backend.crm.collection.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "collection_case")
@Getter
@NoArgsConstructor
public class CollectionCase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "assignee_person_id")
    private Long assigneePersonId;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public static CollectionCase open(Long studentId, LocalDateTime now) {
        CollectionCase collectionCase = new CollectionCase();
        collectionCase.studentId = studentId;
        collectionCase.createdAt = now;
        collectionCase.updatedAt = now;
        return collectionCase;
    }

    public boolean isAssigned() {
        return assigneePersonId != null;
    }

    public void assignTo(Long personId, LocalDateTime now) {
        this.assigneePersonId = personId;
        this.updatedAt = now;
    }

    public String auditSnapshot() {
        return "studentId=" + studentId + ",assigneePersonId=" + assigneePersonId;
    }
}
