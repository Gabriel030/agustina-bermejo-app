package com.red_escuela.backend.identity.controller;

import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.identity.dto.ChangeStaffRoleRequest;
import com.red_escuela.backend.identity.dto.CreateStaffRequest;
import com.red_escuela.backend.identity.dto.StaffRoleChangeImpactResponse;
import com.red_escuela.backend.identity.usecase.staff.ChangeStaffRoleCommand;
import com.red_escuela.backend.identity.usecase.staff.ChangeStaffRoleUseCase;
import com.red_escuela.backend.identity.usecase.staff.GetStaffRoleChangeImpactUseCase;
import com.red_escuela.backend.identity.dto.StaffRecordResponse;
import com.red_escuela.backend.identity.dto.StaffResponse;
import com.red_escuela.backend.identity.dto.UpdateStaffRequest;
import com.red_escuela.backend.identity.usecase.staff.CreateStaffUseCase;
import com.red_escuela.backend.identity.usecase.staff.GetStaffRecordUseCase;
import com.red_escuela.backend.identity.usecase.staff.ListStaffCommand;
import com.red_escuela.backend.identity.usecase.staff.ListStaffUseCase;
import com.red_escuela.backend.identity.usecase.staff.ReactivateStaffUseCase;
import com.red_escuela.backend.identity.usecase.staff.ResetStaffPasswordUseCase;
import com.red_escuela.backend.identity.usecase.staff.StaffUseCaseResult;
import com.red_escuela.backend.identity.usecase.staff.UpdateStaffCommand;
import com.red_escuela.backend.identity.usecase.staff.UpdateStaffUseCase;
import com.red_escuela.backend.identity.usecase.staff.WithdrawStaffUseCase;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import com.red_escuela.backend.identity.infrastructure.SensitiveFieldVisibility;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/staff")
public class StaffController {

    private final CreateStaffUseCase createStaffUseCase;
    private final UpdateStaffUseCase updateStaffUseCase;
    private final ListStaffUseCase listStaffUseCase;
    private final GetStaffRecordUseCase getStaffRecordUseCase;
    private final WithdrawStaffUseCase withdrawStaffUseCase;
    private final ReactivateStaffUseCase reactivateStaffUseCase;
    private final ResetStaffPasswordUseCase resetStaffPasswordUseCase;
    private final ChangeStaffRoleUseCase changeStaffRoleUseCase;
    private final GetStaffRoleChangeImpactUseCase getStaffRoleChangeImpactUseCase;
    private final SensitiveFieldVisibility sensitiveFieldVisibility;

    public StaffController(CreateStaffUseCase createStaffUseCase,
                           UpdateStaffUseCase updateStaffUseCase,
                           ListStaffUseCase listStaffUseCase,
                           GetStaffRecordUseCase getStaffRecordUseCase,
                           WithdrawStaffUseCase withdrawStaffUseCase,
                           ReactivateStaffUseCase reactivateStaffUseCase,
                           ResetStaffPasswordUseCase resetStaffPasswordUseCase,
                           ChangeStaffRoleUseCase changeStaffRoleUseCase,
                           GetStaffRoleChangeImpactUseCase getStaffRoleChangeImpactUseCase,
                           SensitiveFieldVisibility sensitiveFieldVisibility) {
        this.changeStaffRoleUseCase = changeStaffRoleUseCase;
        this.getStaffRoleChangeImpactUseCase = getStaffRoleChangeImpactUseCase;
        this.createStaffUseCase = createStaffUseCase;
        this.updateStaffUseCase = updateStaffUseCase;
        this.listStaffUseCase = listStaffUseCase;
        this.getStaffRecordUseCase = getStaffRecordUseCase;
        this.withdrawStaffUseCase = withdrawStaffUseCase;
        this.reactivateStaffUseCase = reactivateStaffUseCase;
        this.resetStaffPasswordUseCase = resetStaffPasswordUseCase;
        this.sensitiveFieldVisibility = sensitiveFieldVisibility;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresPermission(code = "identity.create_staff", legacyRoles = "ROLE_ADMINISTRATIVO,ROLE_DIRECTOR")
    public StaffResponse createStaff(@Valid @RequestBody CreateStaffRequest request) {
        StaffUseCaseResult result = createStaffUseCase.create(request);
        return StaffResponse.from(result.person(), result.role());
    }

    @PutMapping("/{id}")
    @RequiresPermission(code = "identity.update_staff", legacyRoles = "ROLE_ADMINISTRATIVO,ROLE_DIRECTOR")
    public StaffResponse updateStaff(@PathVariable Long id, @Valid @RequestBody UpdateStaffRequest request) {
        StaffUseCaseResult result = updateStaffUseCase.update(new UpdateStaffCommand(id, request));
        return StaffResponse.from(result.person(), result.role());
    }

    @GetMapping
    @RequiresPermission(code = "identity.read_staff", legacyRoles = "ROLE_ADMINISTRATIVO,ROLE_DIRECTOR")
    public List<StaffResponse> listStaff(
            @RequestParam(required = false) String role,
            @RequestParam(required = false) StatusType status,
            @RequestParam(required = false) String search) {
        return listStaffUseCase.list(new ListStaffCommand(role, status, search))
                .stream()
                .map(result -> StaffResponse.from(result.person(), result.role()))
                .toList();
    }

    @GetMapping("/{id}")
    @RequiresPermission(code = "identity.read_staff", legacyRoles = "ROLE_ADMINISTRATIVO,ROLE_DIRECTOR")
    public StaffRecordResponse getRecord(@PathVariable Long id) {
        var result = getStaffRecordUseCase.getRecord(id);
        return StaffRecordResponse.from(result.person(), result.role(), sensitiveFieldVisibility.currentActorSeesStaffFailedLoginAttempts());
    }

    @PostMapping("/{id}/withdraw")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequiresPermission(code = "identity.withdraw_staff", legacyRoles = "ROLE_ADMINISTRATIVO,ROLE_DIRECTOR")
    public void withdraw(@PathVariable Long id) {
        withdrawStaffUseCase.withdraw(id);
    }

    @PostMapping("/{id}/reactivate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequiresPermission(code = "identity.reactivate_staff", legacyRoles = "ROLE_ADMINISTRATIVO,ROLE_DIRECTOR")
    public void reactivate(@PathVariable Long id) {
        reactivateStaffUseCase.reactivate(id);
    }

    @PutMapping("/{id}/role")
    @Operation(description = "Repetir el mismo cambio responde 409 STAFF_ROLE_UNCHANGED; un Docente con comisiones, actas o mesas vigentes responde 409 STAFF_HAS_ACTIVE_TEACHING_ASSIGNMENTS")
    @RequiresPermission(code = "identity.change_staff_role", legacyRoles = "ROLE_DIRECTOR")
    public StaffResponse changeRole(@PathVariable Long id, @Valid @RequestBody ChangeStaffRoleRequest request) {
        StaffUseCaseResult result = changeStaffRoleUseCase.changeRole(new ChangeStaffRoleCommand(id, request));
        return StaffResponse.from(result.person(), result.role());
    }

    @GetMapping("/role-change-impact")
    @RequiresPermission(code = "identity.change_staff_role", legacyRoles = "ROLE_DIRECTOR")
    public StaffRoleChangeImpactResponse getRoleChangeImpact(@RequestParam String fromRole, @RequestParam String toRole,
                                                             @RequestParam(required = false) Long personId) {
        return getStaffRoleChangeImpactUseCase.get(fromRole, toRole, personId);
    }

    @PostMapping("/{id}/reset-password")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @RequiresPermission(code = "identity.reset_staff_password", legacyRoles = "ROLE_ADMINISTRATIVO,ROLE_DIRECTOR")
    public void resetPassword(@PathVariable Long id) {
        resetStaffPasswordUseCase.resetPassword(id);
    }
}
