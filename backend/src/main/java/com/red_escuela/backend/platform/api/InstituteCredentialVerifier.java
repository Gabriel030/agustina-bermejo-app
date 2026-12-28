package com.red_escuela.backend.platform.api;

public abstract class InstituteCredentialVerifier {

    public abstract Long requireInstituteIdOf(String rawCredential);
}
