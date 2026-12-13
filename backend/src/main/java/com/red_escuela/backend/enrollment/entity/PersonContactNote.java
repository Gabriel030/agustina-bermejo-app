package com.red_escuela.backend.enrollment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "person_contact_note")
@NoArgsConstructor
@Getter
public class PersonContactNote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "person_id", nullable = false)
    private Long personId;

    @Enumerated(EnumType.STRING)
    @Column(name = "context", nullable = false, length = 20)
    private FollowUpContext context;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 20)
    private ContactType type;

    @Column(name = "note", nullable = false, length = 2000)
    private String note;

    @Column(name = "author_person_id")
    private Long authorPersonId;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public static PersonContactNote register(Long personId, FollowUpContext context, ContactType type, String note,
                                             Long authorPersonId, LocalDateTime now) {
        PersonContactNote contact = new PersonContactNote();
        contact.personId = personId;
        contact.context = context;
        contact.type = type;
        contact.note = note;
        contact.authorPersonId = authorPersonId;
        contact.createdAt = now;
        return contact;
    }

    public static PersonContactNote registerBySystem(Long personId, FollowUpContext context, String note, LocalDateTime now) {
        return register(personId, context, ContactType.NOTE, note, null, now);
    }

    public String auditSnapshot() {
        return "type=" + type + ",context=" + context;
    }
}
