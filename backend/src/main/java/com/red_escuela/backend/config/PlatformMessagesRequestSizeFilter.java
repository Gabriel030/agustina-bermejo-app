package com.red_escuela.backend.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 11)
public class PlatformMessagesRequestSizeFilter extends OncePerRequestFilter {

    public static final long MAX_REQUEST_BYTES = 512L * 1024;
    static final String MESSAGES_PATH = "/platform-sync/messages";
    private static final String REJECTION_BODY = "{\"code\":\"PLATFORM_MESSAGES_REQUEST_TOO_LARGE\",\"retryable\":false}";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        boolean messagesRequest = MESSAGES_PATH.equals(request.getRequestURI());
        if (messagesRequest && request.getContentLengthLong() > MAX_REQUEST_BYTES) {
            response.setStatus(HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getWriter().write(REJECTION_BODY);
            return;
        }
        chain.doFilter(request, response);
    }
}
