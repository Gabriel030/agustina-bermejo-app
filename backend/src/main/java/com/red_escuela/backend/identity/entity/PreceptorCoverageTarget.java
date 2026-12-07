package com.red_escuela.backend.identity.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "preceptor_coverage_target")
public class PreceptorCoverageTarget {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "coverage_id", nullable = false)
    private Long coverageId;

    @Column(name = "subject_section_id")
    private Long subjectSectionId;

    @Column(name = "course_section_id")
    private Long courseSectionId;

    @Column(name = "program_cohort_id")
    private Long programCohortId;
}
