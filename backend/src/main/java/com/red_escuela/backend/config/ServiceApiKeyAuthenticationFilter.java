package com.red_escuela.backend.config;

import com.red_escuela.backend.shared.exception.ErrorCodeResponse;
import com.red_escuela.backend.shared.exception.RequestRateLimitExceededException;
import com.red_escuela.backend.shared.ratelimit.KeyedRateLimiter;
import com.red_escuela.backend.website.api.AuthenticatedServiceKey;
import com.red_escuela.backend.website.api.ServiceApiKeyAuthenticator;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.List;
import java.util.Optional;

@Slf4j
class ServiceApiKeyAuthenticationFilter extends OncePerRequestFilter {

    private static final String API_KEY_HEADER = "X-Api-Key";

    private final ServiceApiKeyAuthenticator authenticator;
    private final KeyedRateLimiter requestsByKey;
    private final KeyedRateLimiter failuresByAddress;
    private final JsonErrorResponseWriter errorWriter;

    ServiceApiKeyAuthenticationFilter(ServiceApiKeyAuthenticator authenticator, KeyedRateLimiter requestsByKey,
                                      KeyedRateLimiter failuresByAddress, JsonErrorResponseWriter errorWriter) {
        this.authenticator = authenticator;
        this.requestsByKey = requestsByKey;
        this.failuresByAddress = failuresByAddress;
        this.errorWriter = errorWriter;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {
        Optional<AuthenticatedServiceKey> key = authenticator.authenticate(request.getHeader(API_KEY_HEADER));
        KeyedRateLimiter.Decision decision = key
                .map(authenticated -> requestsByKey.tryConsume(authenticated.keyId()))
                .orElseGet(() -> failuresByAddress.tryConsume(request.getRemoteAddr()));
        try {
            if (!decision.allowed()) {
                reject(response, decision);
                return;
            }
            key.ifPresent(this::authenticate);
            filterChain.doFilter(request, response);
        } finally {
            log.info("Pedido de integración keyId={} ruta={} estado={} ip={}",
                    key.map(AuthenticatedServiceKey::keyId).orElse("-"), request.getRequestURI(),
                    response.getStatus(), request.getRemoteAddr());
        }
    }

    private void authenticate(AuthenticatedServiceKey key) {
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(key.keyId(), null,
                List.of(new SimpleGrantedAuthority(key.authority()))));
        SecurityContextHolder.setContext(context);
    }

    private void reject(HttpServletResponse response, KeyedRateLimiter.Decision decision) throws IOException {
        response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(decision.retryAfter().toSeconds()));
        errorWriter.write(response, HttpStatus.TOO_MANY_REQUESTS.value(),
                ErrorCodeResponse.of(new RequestRateLimitExceededException(decision.retryAfter())));
    }
}
