package com.red_escuela.backend.website.usecase;

import com.red_escuela.backend.website.domain.IssueServiceApiKeyCommand;
import com.red_escuela.backend.website.domain.IssuedServiceApiKey;

public interface IssueServiceApiKeyUseCase {

    IssuedServiceApiKey issueServiceApiKey(IssueServiceApiKeyCommand command);
}
