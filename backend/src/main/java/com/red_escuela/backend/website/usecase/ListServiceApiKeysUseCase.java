package com.red_escuela.backend.website.usecase;

import com.red_escuela.backend.website.domain.ServiceApiKeySummary;
import java.util.List;

public interface ListServiceApiKeysUseCase {

    List<ServiceApiKeySummary> listServiceApiKeys();
}
