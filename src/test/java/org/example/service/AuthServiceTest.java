package org.example.service;

import org.example.dto.request.LoginRequest;
import org.example.dto.request.RegisterRequest;
import org.example.dto.response.AuthResponse;
import org.example.exception.DuplicateResourceException;
import org.example.model.BankAccount;
import org.example.model.Currency;
import org.example.model.Role;
import org.example.model.User;
import org.example.repository.BankAccountRepository;
import org.example.repository.UserRepository;
import org.example.security.JwtService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private BankAccountRepository bankAccountRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private AuthenticationManager authenticationManager;

    @InjectMocks
    private AuthService authService;

    @Test
    @DisplayName("Успешна регистрация: криптира паролата, създава BGN IBAN сметка и връща JWT токен")
    void register_Success() {
        // Arrange
        RegisterRequest request = new RegisterRequest();
        request.setUsername("georgi_georgiev");
        request.setEmail("georgi@example.com");
        request.setFullName("Георги Георгиев");
        request.setPassword("StrongPass123!");

        when(userRepository.existsByUsername("georgi_georgiev")).thenReturn(false);
        when(userRepository.existsByEmail("georgi@example.com")).thenReturn(false);
        when(passwordEncoder.encode("StrongPass123!")).thenReturn("encoded_bcrypt_hash");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(jwtService.generateToken(any(User.class))).thenReturn("mocked.jwt.token");

        // Act
        AuthResponse response = authService.register(request);

        // Assert
        assertNotNull(response);
        assertEquals("mocked.jwt.token", response.getToken());
        assertEquals("georgi_georgiev", response.getUsername());
        assertEquals("USER", response.getRole());
        assertNotNull(response.getDefaultIban());
        assertTrue(response.getDefaultIban().startsWith("BG"));
        assertEquals(22, response.getDefaultIban().length());

        verify(passwordEncoder, times(1)).encode("StrongPass123!");
        verify(userRepository, times(1)).save(any(User.class));
        verify(bankAccountRepository, times(1)).save(any(BankAccount.class));
    }

    @Test
    @DisplayName("Грешка при регистрация със заето потребителско име")
    void register_ThrowsDuplicateResource_WhenUsernameExists() {
        // Arrange
        RegisterRequest request = new RegisterRequest();
        request.setUsername("ivan_ivanov");
        request.setEmail("new@example.com");

        when(userRepository.existsByUsername("ivan_ivanov")).thenReturn(true);

        // Act & Assert
        assertThrows(DuplicateResourceException.class, () -> authService.register(request));
        verify(userRepository, never()).save(any());
        verify(bankAccountRepository, never()).save(any());
    }

    @Test
    @DisplayName("Грешка при регистрация със зает имейл адрес")
    void register_ThrowsDuplicateResource_WhenEmailExists() {
        // Arrange
        RegisterRequest request = new RegisterRequest();
        request.setUsername("new_user");
        request.setEmail("ivan@example.com");

        when(userRepository.existsByUsername("new_user")).thenReturn(false);
        when(userRepository.existsByEmail("ivan@example.com")).thenReturn(true);

        // Act & Assert
        assertThrows(DuplicateResourceException.class, () -> authService.register(request));
        verify(userRepository, never()).save(any());
        verify(bankAccountRepository, never()).save(any());
    }

    @Test
    @DisplayName("Успешен вход (login): връща JWT токен и основния IBAN на клиента")
    void login_Success() {
        // Arrange
        LoginRequest request = new LoginRequest();
        request.setUsername("ivan_ivanov");
        request.setPassword("ChangeMe123!");

        User user = new User("ivan_ivanov", "ivan@example.com", "Иван Иванов", "hashed_pass", Role.USER);
        BankAccount account = new BankAccount("BG37PLNK99992333794420", Currency.BGN, user);
        user.setAccounts(List.of(account));

        when(userRepository.findByUsername("ivan_ivanov")).thenReturn(Optional.of(user));
        when(jwtService.generateToken(user)).thenReturn("valid.login.token");

        // Act
        AuthResponse response = authService.login(request);

        // Assert
        assertNotNull(response);
        assertEquals("valid.login.token", response.getToken());
        assertEquals("ivan_ivanov", response.getUsername());
        assertEquals("USER", response.getRole());
        assertEquals("BG37PLNK99992333794420", response.getDefaultIban());
        verify(authenticationManager, times(1)).authenticate(any(UsernamePasswordAuthenticationToken.class));
    }

    @Test
    @DisplayName("Грешка при вход с невалидна парола (BadCredentialsException)")
    void login_ThrowsBadCredentials_WhenAuthenticationFails() {
        // Arrange
        LoginRequest request = new LoginRequest();
        request.setUsername("ivan_ivanov");
        request.setPassword("WrongPassword!");

        doThrow(new BadCredentialsException("Bad credentials"))
                .when(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));

        // Act & Assert
        assertThrows(BadCredentialsException.class, () -> authService.login(request));
        verify(userRepository, never()).findByUsername(anyString());
        verify(jwtService, never()).generateToken(any());
    }
}
