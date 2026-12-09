package com.hugobumba.cinemasystem.shared;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.BadCredentialsException;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ApiExceptionHandlerTest {

    private final ApiExceptionHandler apiExceptionHandler = new ApiExceptionHandler();

    @Test
    void shouldReturn401WithGenericMessageForBadCredentials() {
        HttpServletRequest request = new MockHttpServletRequest("POST", "/api/auth/login");

        var response = apiExceptionHandler.handleAuthentication(new BadCredentialsException("Bad credentials"), request);

        assertEquals(401, response.getStatusCode().value());
        assertEquals("Invalid email or password", response.getBody().message());
        assertEquals("/api/auth/login", response.getBody().path());
    }
}
