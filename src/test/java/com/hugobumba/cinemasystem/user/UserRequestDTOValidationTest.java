package com.hugobumba.cinemasystem.user;

import com.hugobumba.cinemasystem.user.dtos.UserRequestDTO;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

class UserRequestDTOValidationTest {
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
    void shouldRequireRole() {
        UserRequestDTO dto = new UserRequestDTO();
        dto.setName("John");
        dto.setEmail("john@mail.com");
        dto.setPassword("123");
        dto.setRole(null);

        Set<ConstraintViolation<UserRequestDTO>> violations = validator.validate(dto);

        assertTrue(violations.stream().anyMatch(v -> "User role is required".equals(v.getMessage())));
    }
}
