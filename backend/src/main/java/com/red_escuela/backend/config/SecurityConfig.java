package com.red_escuela.backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.time.Duration;
import java.util.List;
import java.util.function.Supplier;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
    private static final String PLATFORM_ADMIN_ROLE = "PLATFORM_ADMIN";
    private static final Duration CORS_PREFLIGHT_MAX_AGE = Duration.ofHours(1);

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final RequestRateLimitFilter requestRateLimitFilter;
    private final PasswordChangeRequiredFilter passwordChangeRequiredFilter;
    private final NoStoreResponseFilter noStoreResponseFilter;
    private final UnauthenticatedEntryPoint unauthenticatedEntryPoint;
    private final InsufficientPermissionsHandler insufficientPermissionsHandler;
    private final List<String> corsAllowedOrigins;

    public SecurityConfig(
            JwtAuthenticationFilter jwtAuthenticationFilter,
            RequestRateLimitFilter requestRateLimitFilter,
            PasswordChangeRequiredFilter passwordChangeRequiredFilter,
            NoStoreResponseFilter noStoreResponseFilter,
            UnauthenticatedEntryPoint unauthenticatedEntryPoint,
            InsufficientPermissionsHandler insufficientPermissionsHandler,
            @Value("${app.cors.allowed-origins}") List<String> corsAllowedOrigins) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.requestRateLimitFilter = requestRateLimitFilter;
        this.passwordChangeRequiredFilter = passwordChangeRequiredFilter;
        this.noStoreResponseFilter = noStoreResponseFilter;
        this.unauthenticatedEntryPoint = unauthenticatedEntryPoint;
        this.insufficientPermissionsHandler = insufficientPermissionsHandler;
        this.corsAllowedOrigins = corsAllowedOrigins;
    }

    private static AuthorizationDecision authenticatedExceptPlatformAdmin(
            Supplier<? extends Authentication> authentication, RequestAuthorizationContext context) {
        Authentication current = authentication.get();
        boolean authenticated = current != null && current.isAuthenticated()
                && !(current instanceof AnonymousAuthenticationToken);
        boolean platformAdmin = authenticated && current.getAuthorities().stream()
                .anyMatch(authority -> ("ROLE_" + PLATFORM_ADMIN_ROLE).equals(authority.getAuthority()));
        return new AuthorizationDecision(authenticated && !platformAdmin);
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(corsAllowedOrigins);
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "Idempotency-Key", "If-Match", "X-Requested-With"));
        configuration.setExposedHeaders(List.of("X-Total-Count", "Retry-After", "X-Request-Id", "Content-Disposition"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(CORS_PREFLIGHT_MAX_AGE);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .headers(headers -> headers
                .httpStrictTransportSecurity(hsts -> hsts.includeSubDomains(true).maxAgeInSeconds(31536000))
                .contentTypeOptions(Customizer.withDefaults())
                .frameOptions(frame -> frame.deny())
                .referrerPolicy(referrer -> referrer.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER))
                .contentSecurityPolicy(csp -> csp.policyDirectives("default-src 'none'; frame-ancestors 'none'"))
                .permissionsPolicyHeader(permissions -> permissions.policy("camera=(), microphone=(), geolocation=(), payment=()")))
            .exceptionHandling(handling -> handling
                .authenticationEntryPoint(unauthenticatedEntryPoint)
                .accessDeniedHandler(insufficientPermissionsHandler))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/auth/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/prospects").permitAll()
                .requestMatchers(HttpMethod.GET, "/institutions").permitAll()
                .requestMatchers(HttpMethod.GET, "/institution/branding", "/institution/branding/*").permitAll()
                .requestMatchers(HttpMethod.GET, "/institution/manifest.webmanifest").permitAll()
                .requestMatchers("/error").permitAll()
                .requestMatchers(HttpMethod.POST, "/payments/mp-webhook").permitAll()
                .requestMatchers(HttpMethod.GET, "/verify-email").permitAll()
                .requestMatchers(HttpMethod.POST, "/cancel-email-change").permitAll()
                .requestMatchers(HttpMethod.POST, "/email-change-preview").permitAll()
                .requestMatchers(HttpMethod.POST, "/approve-email-change").permitAll()
                .requestMatchers(HttpMethod.GET, "/public/modules").permitAll()
                .requestMatchers(HttpMethod.GET, "/legal/documents/current").permitAll()
                .requestMatchers(HttpMethod.GET, "/public/documents/*").permitAll()
                .requestMatchers(HttpMethod.GET, "/public/offering-images/*").permitAll()
                .requestMatchers(HttpMethod.GET, "/public/calendar/*.ics").permitAll()
                .requestMatchers(HttpMethod.GET, "/public/unsubscribe/*").permitAll()
                .requestMatchers(HttpMethod.POST, "/public/unsubscribe/*").permitAll()
                .requestMatchers(HttpMethod.POST, "/public/monitoring/tunnel").permitAll()
                .requestMatchers(HttpMethod.POST, "/platform-sync/heartbeat").permitAll()
                .requestMatchers(HttpMethod.POST, "/platform-sync/messages").permitAll()
                .requestMatchers(HttpMethod.PUT, "/platform-sync/feedback/*/attachments/*").permitAll()
                .requestMatchers("/platform/**").hasRole(PLATFORM_ADMIN_ROLE)
                .requestMatchers("/me/modules").authenticated()
                .requestMatchers("/me/mfa/**").authenticated()
                .requestMatchers("/me/passkeys/**").authenticated()
                .requestMatchers(HttpMethod.GET, "/backups/status").authenticated()
                .requestMatchers(HttpMethod.GET, "/me").authenticated()
                .anyRequest().access(SecurityConfig::authenticatedExceptPlatformAdmin))
            .addFilterBefore(noStoreResponseFilter, UsernamePasswordAuthenticationFilter.class)
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
            .addFilterAfter(passwordChangeRequiredFilter, JwtAuthenticationFilter.class)
            .addFilterAfter(requestRateLimitFilter, JwtAuthenticationFilter.class);
        return http.build();
    }
}
