package com.red_escuela.backend.website.usecase;

import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.website.domain.ServiceApiKeySummary;
import java.util.List;
import com.red_escuela.backend.website.service.ServiceApiKeyLister;

@UseCase
public class ListServiceApiKeysService implements ListServiceApiKeysUseCase {

    private final ServiceApiKeyLister serviceApiKeyLister;

    public ListServiceApiKeysService(ServiceApiKeyLister serviceApiKeyLister) {
        this.serviceApiKeyLister = serviceApiKeyLister;
    }

    @Override
    public List<ServiceApiKeySummary> listServiceApiKeys() {
        return serviceApiKeyLister.listServiceApiKeys();
    }
}
