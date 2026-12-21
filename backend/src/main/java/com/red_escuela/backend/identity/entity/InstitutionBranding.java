package com.red_escuela.backend.identity.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@Entity
@Table(name = "institution_branding")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class InstitutionBranding {

    @Id
    @Column(name = "kind", nullable = false, length = 10)
    private String kind;

    @Column(name = "content_type", nullable = false, length = 40)
    private String contentType;

    @Column(name = "content", nullable = false)
    private byte[] content;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "updated_by_id")
    private Long updatedById;

    public static InstitutionBranding of(String kind, String contentType, byte[] content, LocalDateTime updatedAt, Long updatedById) {
        InstitutionBranding branding = new InstitutionBranding();
        branding.kind = kind;
        branding.replace(contentType, content, updatedAt, updatedById);
        return branding;
    }

    public void replace(String newContentType, byte[] newContent, LocalDateTime at, Long byId) {
        this.contentType = newContentType;
        this.content = newContent;
        this.updatedAt = at;
        this.updatedById = byId;
    }
}
