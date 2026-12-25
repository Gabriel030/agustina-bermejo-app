package com.red_escuela.backend.identity.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "role")
public class Role {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, unique = true)
    private String name;

    @Column(name = "description")
    private String description;

    @Column(name = "label", nullable = false)
    private String label;

    @Column(name = "system", nullable = false)
    private boolean system;

    @Column(name = "staff", nullable = false)
    private boolean staff;

    @Column(name = "teaches", nullable = false)
    private boolean teaches;

    @Column(name = "admits_preceptor_assignment", nullable = false)
    private boolean admitsPreceptorAssignment;

    @Column(name = "assignable_as_owner", nullable = false)
    private boolean assignableAsOwner;

    @Enumerated(EnumType.STRING)
    @Column(name = "money_access", nullable = false)
    private MoneyAccess moneyAccess = MoneyAccess.NONE;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    public boolean isAssignableStaff() {
        return staff && !system;
    }
}
