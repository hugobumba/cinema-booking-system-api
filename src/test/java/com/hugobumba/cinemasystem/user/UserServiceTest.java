package com.hugobumba.cinemasystem.user;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    @Test
    void createUserShouldRejectDuplicateEmail() {
        User user = buildUser("john@mail.com", "123", UserRole.CUSTOMER);
        when(userRepository.findByEmail("john@mail.com")).thenReturn(Optional.of(new User()));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> userService.createUser(user));

        assertEquals("Email already in use: john@mail.com", ex.getMessage());
    }

    @Test
    void updateUserShouldEncodePasswordBeforeSaving() {
        User existing = buildUser("old@mail.com", "old", UserRole.CUSTOMER);
        User update = buildUser("new@mail.com", "plain", UserRole.ADMIN);

        when(userRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(userRepository.findByEmail("new@mail.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("plain")).thenReturn("encoded");
        when(userRepository.save(existing)).thenReturn(existing);

        User result = userService.updateUser(update);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertEquals("encoded", captor.getValue().getPassword());
        assertEquals(UserRole.ADMIN, result.getRole());
        assertEquals("new@mail.com", result.getEmail());
    }

    private User buildUser(String email, String password, UserRole role) {
        User user = new User();
        user.setId(1L);
        user.setName("John");
        user.setEmail(email);
        user.setPassword(password);
        user.setRole(role);
        return user;
    }
}
