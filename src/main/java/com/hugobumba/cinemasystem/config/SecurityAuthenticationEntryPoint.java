package com.hugobumba.cinemasystem.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.NonNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.time.Instant;

@Component
public class SecurityAuthenticationEntryPoint implements AuthenticationEntryPoint {
    private static final Logger logger = LoggerFactory.getLogger(SecurityAuthenticationEntryPoint.class);

    @Override
    public void commence(
            HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull AuthenticationException authException
    ) throws IOException {
        String message = (String) request.getAttribute("security.error.message");
        if (message == null || message.isBlank()) {
            message = "Authentication is required";
        }
        logger.warn(
                "event=security_401 method={} path={} remoteIp={} message=\"{}\"",
                request.getMethod(),
                request.getRequestURI(),
                request.getRemoteAddr(),
                escape(message)
        );

        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(
                "{\"timestamp\":\"" + Instant.now() + "\","
                        + "\"status\":401,"
                        + "\"error\":\"Unauthorized\","
                        + "\"message\":\"" + escape(message) + "\","
                        + "\"path\":\"" + escape(request.getRequestURI()) + "\","
                        + "\"errors\":null}"
        );
    }

    private String escape(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"");
    }
}
