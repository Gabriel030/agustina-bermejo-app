package com.red_escuela.backend.platform.domain;

public record RegisterInstituteCommand(String name, String webAddress, RequestInstituteAdminCommand firstAdmin) {

    public RegisterInstituteCommand(String name, String webAddress) {
        this(name, webAddress, null);
    }
}
