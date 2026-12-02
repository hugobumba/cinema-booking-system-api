package com.hugobumba.cinemasystem.auth;

import com.hugobumba.cinemasystem.auth.dtos.AuthResponseDTO;
import com.hugobumba.cinemasystem.auth.dtos.LoginRequestDTO;
import com.hugobumba.cinemasystem.auth.dtos.RegisterRequestDTO;
import com.hugobumba.cinemasystem.user.User;
import com.hugobumba.cinemasystem.user.UserRepository;
import com.hugobumba.cinemasystem.user.UserRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private JwtService jwtService;
    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthService authService;

    @Test
    void loginShouldAuthenticateAndReturnJwt() {
        LoginRequestDTO request = new LoginRequestDTO();
        request.setEmail("user@mail.com");
        request.setPassword("secret");

        User user = new User();
        user.setId(7L);
        user.setEmail("user@mail.com");
        user.setRole(UserRole.CUSTOMER);

        when(userRepository.findByEmail("user@mail.com")).thenReturn(Optional.of(user));
        when(jwtService.generateToken(user)).thenReturn("jwt-token");

        AuthResponseDTO response = authService.login(request);

        ArgumentCaptor<UsernamePasswordAuthenticationToken> tokenCaptor = ArgumentCaptor.forClass(UsernamePasswordAuthenticationToken.class);
        verify(authenticationManager).authenticate(tokenCaptor.capture());
        assertEquals("user@mail.com", tokenCaptor.getValue().getPrincipal());
        assertEquals("secret", tokenCaptor.getValue().getCredentials());
        assertEquals("jwt-token", response.getAccessToken());
        assertEquals("Bearer", response.getTokenType());
        assertEquals(UserRole.CUSTOMER, response.getRole());
    }

    @Test
    void loginShouldNotIssueJwtWhenAuthenticationIsRejected() {
        LoginRequestDTO request = new LoginRequestDTO();
        request.setEmail("user@mail.com");
        request.setPassword("wrong-password");
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThrows(BadCredentialsException.class, () -> authService.login(request));

        verify(userRepository, never()).findByEmail(anyString());
        verify(jwtService, never()).generateToken(any(User.class));
    }

    @Test
    void registerShouldFailWhenEmailAlreadyExists() {
        RegisterRequestDTO request = new RegisterRequestDTO();
        request.setName("John");
        request.setEmail("john@mail.com");
        request.setPassword("123456");

        when(userRepository.findByEmail("john@mail.com")).thenReturn(Optional.of(new User()));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> authService.register(request));

        assertEquals("Email already in use: john@mail.com", ex.getMessage());
    }

    @Test
    void registerShouldEncodePasswordAndForceCustomerRole() {
        RegisterRequestDTO request = new RegisterRequestDTO();
        request.setName("John");
        request.setEmail("john@mail.com");
        request.setPassword("123456");

        User saved = new User();
        saved.setId(10L);
        saved.setEmail("john@mail.com");
        saved.setRole(UserRole.CUSTOMER);

        when(userRepository.findByEmail("john@mail.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("123456")).thenReturn("encoded-pass");
        when(userRepository.save(any(User.class))).thenReturn(saved);
        when(jwtService.generateToken(saved)).thenReturn("jwt");

        AuthResponseDTO response = authService.register(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertEquals("encoded-pass", userCaptor.getValue().getPassword());
        assertEquals(UserRole.CUSTOMER, userCaptor.getValue().getRole());
        assertEquals("jwt", response.getAccessToken());
    }
}
