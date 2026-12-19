package com.red_escuela.backend.shared.module;

import com.red_escuela.backend.shared.permission.AuthenticatedRoles;
import java.util.List;
import org.springframework.http.HttpMethod;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component
public class PreceptorAmountsVisibilityPolicy {

    private static final String PRECEPTOR = "PRECEPTOR";
    private static final List<String> AMOUNT_VIEWERS = List.of("DIRECTOR", "SUBDIRECTOR", "ADMINISTRATIVO", "PLATFORM_ADMIN");

    public boolean hidesAmounts(HttpMethod method, Authentication authentication) {
        return HttpMethod.GET.equals(method) && isScopedPreceptor(authentication);
    }

    public boolean isScopedPreceptor(Authentication authentication) {
        if (authentication == null) {
            return false;
        }
        List<String> roles = AuthenticatedRoles.namesOf(authentication);
        return roles.contains(PRECEPTOR) && roles.stream().noneMatch(AMOUNT_VIEWERS::contains);
    }
}
