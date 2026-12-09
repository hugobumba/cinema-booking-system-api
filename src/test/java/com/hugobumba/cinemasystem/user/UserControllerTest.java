package com.hugobumba.cinemasystem.user;

import com.hugobumba.cinemasystem.user.dtos.UserResponseDTO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.security.Principal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock
    private UserService userService;

    @InjectMocks
    private UserController userController;

    @Test
    void getUsersByRoleShouldMapServiceResult() {
        User user = new User();
        user.setId(1L);
        user.setName("John");
        user.setEmail("john@mail.com");
        user.setRole(UserRole.CUSTOMER);
        when(userService.getUsersByRole(UserRole.CUSTOMER)).thenReturn(List.of(user));

        List<UserResponseDTO> result = userController.getUsersByRole(UserRole.CUSTOMER);

        verify(userService).getUsersByRole(UserRole.CUSTOMER);
        assertEquals(1, result.size());
        assertEquals("john@mail.com", result.get(0).getEmail());
    }

    @Test
    void getCurrentUserShouldResolveByPrincipalEmail() {
        User user = new User();
        user.setId(5L);
        user.setName("Ana");
        user.setEmail("ana@mail.com");
        user.setRole(UserRole.ADMIN);
        Principal principal = () -> "ana@mail.com";

        when(userService.getUserByEmail("ana@mail.com")).thenReturn(user);

        UserResponseDTO result = userController.getCurrentUser(principal);

        verify(userService).getUserByEmail("ana@mail.com");
        assertEquals(5L, result.getId());
        assertEquals("ana@mail.com", result.getEmail());
        assertEquals(UserRole.ADMIN, result.getRole());
    }
}
