package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.dto.RolePermissionDifference;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.dto.WithdrawStudentRequest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.PersonPermissionEffect;
import com.red_escuela.backend.identity.entity.PersonPasskey;
import com.red_escuela.backend.identity.entity.PreceptorAssignment;
import com.red_escuela.backend.identity.entity.PreceptorCoverage;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import com.red_escuela.backend.shared.domain.StatusType;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
public class IdentityAuditRecorder {

    private static final int AUDIT_VALUE_MAX_LENGTH = 100;

    private final AuditTrail auditTrail;

    public IdentityAuditRecorder(AuditTrail auditTrail) {
        this.auditTrail = auditTrail;
    }

    public void recordPasswordResetCompleted(Person person) {
        auditTrail.record(new AuditRecord(AuditAction.PASSWORD_RESET_COMPLETED, AuditEntityType.PERSON,
                person.getId(), null, null, null));
    }

    public void recordSessionUnlocked(Person person) {
        auditTrail.record(new AuditRecord(AuditAction.SESSION_UNLOCKED, AuditEntityType.PERSON,
                person.getId(), null, null, null));
    }

    public void recordPasskeyRegistered(PersonPasskey passkey) {
        recordPasskeyChange(AuditAction.PASSKEY_REGISTERED, passkey);
    }

    public void recordPasskeyRenamed(PersonPasskey passkey) {
        recordPasskeyChange(AuditAction.PASSKEY_RENAMED, passkey);
    }

    public void recordPasskeyRemoved(PersonPasskey passkey) {
        recordPasskeyChange(AuditAction.PASSKEY_REMOVED, passkey);
    }

    public void recordPasskeySuspectCounter(PersonPasskey passkey) {
        recordPasskeyChange(AuditAction.PASSKEY_SUSPECT_COUNTER, passkey);
    }

    public void recordPasskeysRevoked(Long personId, List<PersonPasskey> passkeys, String reason) {
        String ids = passkeys.stream().map(passkey -> String.valueOf(passkey.getId())).collect(Collectors.joining(","));
        String value = "count=" + passkeys.size() + ";ids=" + ids;
        String boundedValue = value.length() > AUDIT_VALUE_MAX_LENGTH ? value.substring(0, AUDIT_VALUE_MAX_LENGTH) : value;
        auditTrail.record(new AuditRecord(AuditAction.PASSKEYS_REVOKED, AuditEntityType.PERSON, personId, null, boundedValue, reason));
    }

    private void recordPasskeyChange(AuditAction action, PersonPasskey passkey) {
        auditTrail.record(new AuditRecord(action, AuditEntityType.PERSON, passkey.getPersonId(), null,
                "passkeyId=" + passkey.getId() + ";name=" + passkey.getDeviceName(), null));
    }

    public void recordPreceptorAssigned(PreceptorAssignment assignment) {
        auditTrail.record(new AuditRecord(AuditAction.PRECEPTOR_ASSIGNED, AuditEntityType.PRECEPTOR_ASSIGNMENT,
                assignment.getId(), null, describe(assignment), null));
    }

    public void recordPreceptorUnassigned(PreceptorAssignment assignment) {
        auditTrail.record(new AuditRecord(AuditAction.PRECEPTOR_UNASSIGNED, AuditEntityType.PRECEPTOR_ASSIGNMENT,
                assignment.getId(), describe(assignment), null, null));
    }

    public void recordPreceptorCoverageCreated(PreceptorCoverage coverage, String targets) {
        auditTrail.record(new AuditRecord(AuditAction.PRECEPTOR_COVERAGE_CREATED, AuditEntityType.PRECEPTOR_COVERAGE,
                coverage.getId(), null, describe(coverage), targets));
    }

    public void recordPreceptorCoverageEnded(PreceptorCoverage coverage, String targets) {
        auditTrail.record(new AuditRecord(AuditAction.PRECEPTOR_COVERAGE_ENDED, AuditEntityType.PRECEPTOR_COVERAGE,
                coverage.getId(), describe(coverage), null, targets));
    }

    public void recordPreceptorCoverageCancelled(PreceptorCoverage coverage, String targets) {
        auditTrail.record(new AuditRecord(AuditAction.PRECEPTOR_COVERAGE_CANCELLED, AuditEntityType.PRECEPTOR_COVERAGE,
                coverage.getId(), describe(coverage), null, targets));
    }

    private String describe(PreceptorCoverage coverage) {
        return "holder=" + coverage.getHolderPersonId() + ";replacement=" + coverage.getReplacementPersonId()
                + ";" + coverage.getStartsOn() + ".." + coverage.getEndsOn();
    }

    public void recordPreceptorCoverageReassigned(Long preceptorId, int targetCount, int reassignedCount, int alreadyAssignedCount) {
        auditTrail.record(new AuditRecord(AuditAction.PRECEPTOR_ASSIGNED, AuditEntityType.PERSON,
                preceptorId, null,
                "batch;targets=" + targetCount + ";reassigned=" + reassignedCount + ";already=" + alreadyAssignedCount, null));
    }

    private String describe(PreceptorAssignment assignment) {
        return "personId=" + assignment.getPersonId() + ";" + describeTarget(assignment);
    }

    private String describeTarget(PreceptorAssignment assignment) {
        if (assignment.getSubjectSectionId() != null) {
            return "subjectSectionId=" + assignment.getSubjectSectionId();
        }
        if (assignment.getCourseSectionId() != null) {
            return "courseSectionId=" + assignment.getCourseSectionId();
        }
        if (assignment.getProgramCohortId() != null) {
            return "programCohortId=" + assignment.getProgramCohortId();
        }
        return "courseId=" + assignment.getCourseId();
    }

    public void recordStaffRoleChanged(Person person, String previousRole, String newRole, String reason) {
        auditTrail.record(new AuditRecord(AuditAction.STAFF_ROLE_CHANGED, AuditEntityType.PERSON,
                person.getId(), previousRole, newRole, reason));
    }

    public void recordStaffCreated(Person person, String initialRole) {
        auditTrail.record(new AuditRecord(AuditAction.STAFF_CREATED, AuditEntityType.PERSON,
                person.getId(), null, initialRole, null));
    }

    public void recordPermissionGridChanged(Long permissionId, String role, boolean granted, String reason) {
        recordPermissionChange(AuditAction.PERMISSION_GRID_CHANGED, permissionId, role, granted, reason);
    }

    public void recordPermissionSensitiveChanged(Long permissionId, String permissionCode, String role, boolean granted,
                                                 String reason) {
        String subject = permissionCode + ":" + role;
        if (subject.length() + ":DENIED".length() > AUDIT_VALUE_MAX_LENGTH) {
            subject = permissionCode;
        }
        recordPermissionChange(AuditAction.PERMISSION_SENSITIVE_CHANGED, permissionId, subject, granted, reason);
    }

    public void recordRoleCreated(Role role, String copiedFrom, int permissionCount, String reason) {
        recordRoleChange(AuditAction.ROLE_CREATED, role, copiedFrom, role.getName() + ":" + permissionCount, reason);
    }

    public void recordRoleUpdated(Role role, String previousLabel, String label, String reason) {
        recordRoleChange(AuditAction.ROLE_UPDATED, role, previousLabel, label, reason);
    }

    public void recordRoleBaseRestored(Role role, RolePermissionDifference difference, String reason) {
        recordRoleChange(AuditAction.ROLE_UPDATED, role, role.getName() + ":ADDED:" + difference.added().size(),
                role.getName() + ":REMOVED:" + difference.removed().size(), reason);
    }

    public void recordRoleDeleted(Role role, String reason) {
        recordRoleChange(AuditAction.ROLE_DELETED, role, role.getName(), null, reason);
    }

    private void recordRoleChange(AuditAction action, Role role, String previous, String current, String reason) {
        auditTrail.record(new AuditRecord(action, AuditEntityType.ROLE, role.getId(), previous, current, reason));
    }

    private void recordPermissionChange(AuditAction action, Long permissionId, String subject, boolean granted,
                                        String reason) {
        auditTrail.record(new AuditRecord(action, AuditEntityType.PERMISSION, permissionId,
                subject + ":" + (granted ? "DENIED" : "GRANTED"), subject + ":" + (granted ? "GRANTED" : "DENIED"),
                reason));
    }

    public void recordPersonPermissionGranted(Long personId, String permissionCode, String role,
                                              PersonPermissionEffect effect, String reason) {
        AuditAction action = effect == PersonPermissionEffect.ADDED
                ? AuditAction.PERSON_PERMISSION_EXTENDED : AuditAction.PERSON_PERMISSION_REDUCED;
        recordPersonPermissionChange(action, personId, permissionCode, role, "NONE", effect.name(), reason);
    }

    public void recordPersonPermissionRevoked(Long personId, String permissionCode, String role,
                                              PersonPermissionEffect effect, String reason) {
        recordPersonPermissionChange(AuditAction.PERSON_PERMISSION_REVOKED, personId, permissionCode, role,
                effect.name(), "NONE", reason);
    }

    public void recordPersonPermissionMadeRedundant(Long personId, String permissionCode, String role,
                                                    PersonPermissionEffect effect, String reason) {
        String subject = permissionCode + ":" + role + ":";
        auditTrail.recordAsSystem(new AuditRecord(AuditAction.PERSON_PERMISSION_REVOKED, AuditEntityType.PERSON,
                personId, bounded(subject + effect.name()), bounded(subject + "NONE"), reason));
    }

    public void recordPersonPermissionExpired(Long personId, String permissionCode, String role,
                                              PersonPermissionEffect effect, String reason) {
        recordPersonPermissionChange(AuditAction.PERSON_PERMISSION_EXPIRED, personId, permissionCode, role,
                effect.name(), "NONE", reason);
    }

    public void recordPersonPermissionsRestored(Long personId, String role, int restoredCount, String reason) {
        auditTrail.record(new AuditRecord(AuditAction.PERSON_PERMISSIONS_RESTORED, AuditEntityType.PERSON, personId,
                null, bounded("role=" + role + ";count=" + restoredCount), reason));
    }

    private void recordPersonPermissionChange(AuditAction action, Long personId, String permissionCode, String role,
                                              String previous, String current, String reason) {
        String subject = permissionCode + ":" + role + ":";
        auditTrail.record(new AuditRecord(action, AuditEntityType.PERSON, personId,
                bounded(subject + previous), bounded(subject + current), reason));
    }

    private static String bounded(String value) {
        return value.length() > AUDIT_VALUE_MAX_LENGTH ? value.substring(0, AUDIT_VALUE_MAX_LENGTH) : value;
    }

    public void recordPasswordChanged(Person person) {
        auditTrail.record(new AuditRecord(AuditAction.PASSWORD_CHANGED, AuditEntityType.PERSON,
                person.getId(), null, null, null));
    }

    public void recordStudentWithdrawn(Long studentId, WithdrawStudentRequest request) {
        auditTrail.record(new AuditRecord(AuditAction.STUDENT_WITHDRAWN, AuditEntityType.STUDENT, studentId,
                null, StatusType.DELETED.name(), request.reason().name()));
    }
}
