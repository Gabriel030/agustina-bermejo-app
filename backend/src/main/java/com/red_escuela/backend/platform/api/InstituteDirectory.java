package com.red_escuela.backend.platform.api;

import com.red_escuela.backend.platform.model.InstituteReference;

import java.util.List;

public abstract class InstituteDirectory {

    public abstract List<InstituteReference> listInstitutes();
}
