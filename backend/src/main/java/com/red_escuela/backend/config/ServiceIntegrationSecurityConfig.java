package com.red_escuela.backend.config;

import com.red_escuela.backend.shared.ratelimit.KeyedRateLimiter;
import com.red_escuela.backend.website.api.ServiceApiKeyAuthenticator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import java.time.Clock;
import java.time.Duration;

@Configuration
public class ServiceIntegrationSecurityConfig {

    private static final String INTEGRATION_PATHS = "/integrations/**";
    private static final String CATALOG_PATHS = "/integrations/web/v1/**";
    private static final String CATALOG_READ = "catalog:read";
    private static final Duration IDLE_WINDOW = Duration.ofMinutes(30);

    @Bean
    @Order(2)
    public SecurityFilterChain serviceIntegrationSecurityFilterChain(
            HttpSecurity http,
            ServiceApiKeyAuthenticator authenticator,
            UnauthenticatedEntryPoint unauthenticatedEntryPoint,
            InsufficientPermissionsHandler insufficientPermissionsHandler,
            JsonErrorResponseWriter errorWriter,
            Clock clock,
            @Value("${app.rate-limit.max-tracked-keys:50000}") int maxTrackedKeys,
            @Value("${app.rate-limit.service-key.per-minute:120}") int requestsPerMinute,
            @Value("${app.rate-limit.service-key-failure.per-minute:30}") int failuresPerMinute) throws Exception {
        ServiceApiKeyAuthenticationFilter filter = new ServiceApiKeyAuthenticationFilter(
                authenticator,
                new KeyedRateLimiter(requestsPerMinute, requestsPerMinute, maxTrackedKeys, IDLE_WINDOW, clock),
                new KeyedRateLimiter(failuresPerMinute, failuresPerMinute, maxTrackedKeys, IDLE_WINDOW, clock),
                errorWriter);
        http
            .securityMatcher(INTEGRATION_PATHS)
            .csrf(AbstractHttpConfigurer::disable)
            .requestCache(AbstractHttpConfigurer::disable)
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(handling -> handling
                .authenticationEntryPoint(unauthenticatedEntryPoint)
                .accessDeniedHandler(insufficientPermissionsHandler))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.GET, CATALOG_PATHS).hasAuthority(CATALOG_READ)
                .anyRequest().denyAll())
            .addFilterBefore(filter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
