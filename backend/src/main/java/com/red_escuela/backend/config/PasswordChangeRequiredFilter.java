package com.red_escuela.backend.config;

import com.red_escuela.backend.shared.exception.ErrorCodeResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.lang.NonNull;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class PasswordChangeRequiredFilter extends OncePerRequestFilter {
    private static final String OWN_PROFILE_PATH = "/me";
    private static final String OWN_PASSWORD_PATH = "/me/password";
    private static final String AUTH_PREFIX = "/auth/";

    private final JsonErrorResponseWriter errorWriter;

    public PasswordChangeRequiredFilter(JsonErrorResponseWriter errorWriter) {
        this.errorWriter = errorWriter;
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws ServletException, IOException {
        if (mustChangePassword() && !isAllowedWhilePending(request)) {
            errorWriter.write(response, HttpStatus.FORBIDDEN.value(), ErrorCodeResponse.PASSWORD_CHANGE_REQUIRED_CODE);
            return;
        }
        filterChain.doFilter(request, response);
    }

    private boolean mustChangePassword() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null
                && authentication.getDetails() instanceof PasswordChangeRequirement requirement
                && requirement.required();
    }

    private boolean isAllowedWhilePending(HttpServletRequest request) {
        String method = request.getMethod();
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (HttpMethod.OPTIONS.matches(method) || path.startsWith(AUTH_PREFIX)) {
            return true;
        }
        if (HttpMethod.GET.matches(method) && OWN_PROFILE_PATH.equals(path)) {
            return true;
        }
        return HttpMethod.PUT.matches(method) && OWN_PASSWORD_PATH.equals(path);
    }
}
