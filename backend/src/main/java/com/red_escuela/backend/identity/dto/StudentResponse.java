package com.red_escuela.backend.identity.dto;

import com.red_escuela.backend.identity.domain.AccountStatus;
import com.red_escuela.backend.shared.time.ApplicationTime;
import io.swagger.v3.oas.annotations.media.Schema;
import com.red_escuela.backend.identity.api.StudentAttendanceRisk;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;

import java.time.LocalDateTime;
import java.util.List;

public record StudentResponse(
        Long id, Long personId, String nombre, String apellido, String dni,
        String username, String email, StudentOnboardingStatus onboardingStatus,
        String status, Boolean emailVerified, @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDateTime registeredAt, @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) LocalDateTime withdrawnAt,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) String withdrawalReason, @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) boolean hasAvatar,
        StudentAttendanceRisk attendanceRisk, List<String> missingRequiredDocuments,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) List<String> cohortCodes,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) String legajo,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) List<String> careerNames,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) AccountStatus accountStatus) {

    public static StudentResponse from(Student student, boolean includeWithdrawalReason) {
        return from(student, includeWithdrawalReason, StudentAttendanceRisk.NONE, List.of(), List.of(), List.of());
    }

    public static StudentResponse from(Student student, boolean includeWithdrawalReason,
                                       StudentAttendanceRisk attendanceRisk, List<String> missingRequiredDocuments,
                                       List<String> cohortCodes, List<String> careerNames) {
        var person = student.getPerson();
        return new StudentResponse(
                student.getId(),
                person.getId(),
                person.getName(),
                person.getLastname(),
                person.getDni(),
                person.getUsername(),
                person.emailValue(),
                student.getOnboardingStatus(),
                person.getStatus() == null ? null : person.getStatus().name(),
                person.getEmailVerified(),
                student.getRegisteredAt(),
                student.getWithdrawnAt(),
                includeWithdrawalReason && student.getWithdrawalReason() != null
                        ? student.getWithdrawalReason().name() : null,
                person.getAvatarPath() != null,
                attendanceRisk,
                missingRequiredDocuments,
                cohortCodes,
                person.getFile(),
                careerNames,
                person.accountStatus(ApplicationTime.now()));
    }
}
