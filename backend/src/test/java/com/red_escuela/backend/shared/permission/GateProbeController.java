package com.red_escuela.backend.shared.permission;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("gate-probe")
class GateProbeController {

    private final GateProbeService service;

    GateProbeController(GateProbeService service) {
        this.service = service;
    }

    @GetMapping("/probe/controller")
    @PreAuthorize("@permissionGate.allows(authentication, 'probe.read')")
    String controllerGate() {
        return "controller-ok";
    }

    @GetMapping("/probe/single")
    @PreAuthorize("@permissionGate.allows(authentication, 'probe.single')")
    String singleRole() {
        return "single-ok";
    }

    @GetMapping("/probe/usecase")
    String usecaseGate() {
        return service.execute();
    }

    @GetMapping("/probe/meta")
    @RequiresPermission(code = "probe.meta")
    String metaGate() {
        return "meta-ok";
    }

    @GetMapping("/probe/no-inheritance")
    @RequiresPermissionWithoutInheritance(code = "probe.noinherit")
    String withoutInheritance() {
        return "no-inheritance-ok";
    }
}
