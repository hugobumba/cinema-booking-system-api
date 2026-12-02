package com.hugobumba.cinemasystem.auth;

import com.hugobumba.cinemasystem.auth.dtos.RegisterRequestDTO;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

class RegisterRequestDTOValidationTest {
    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        validatorFactory.close();
    }

    @Test
    void shouldValidateRequiredFields() {
        RegisterRequestDTO dto = new RegisterRequestDTO();

        Set<ConstraintViolation<RegisterRequestDTO>> violations = validator.validate(dto);

        assertTrue(violations.stream().anyMatch(v -> "Name is required".equals(v.getMessage())));
        assertTrue(violations.stream().anyMatch(v -> "Email is required".equals(v.getMessage())));
        assertTrue(violations.stream().anyMatch(v -> "Password is required".equals(v.getMessage())));
    }

    @Test
    void shouldValidateEmailFormat() {
        RegisterRequestDTO dto = new RegisterRequestDTO();
        dto.setName("John");
        dto.setEmail("invalid");
        dto.setPassword("123456");

        Set<ConstraintViolation<RegisterRequestDTO>> violations = validator.validate(dto);

        assertTrue(violations.stream().anyMatch(v -> "Email must be valid".equals(v.getMessage())));
    }
}
