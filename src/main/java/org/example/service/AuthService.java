package org.example.service;

import org.antlr.v4.runtime.Token;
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
import org.example.util.IbanGenerator;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final BankAccountRepository bankAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    public AuthService(
            UserRepository userRepository,
            BankAccountRepository bankAccountRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuthenticationManager authenticationManager) {
        this.userRepository = userRepository;
        this.bankAccountRepository = bankAccountRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request){
        if(userRepository.existsByUsername(request.getUsername())){
            throw new DuplicateResourceException("Потребителското име: " + request.getUsername() + "вече е заето.");
        }
        if(userRepository.existsByEmail(request.getEmail())){
            throw new DuplicateResourceException("Имейл адреса: " + request.getEmail() + " вече е регистриран.");
        }

        User user = new User(
                request.getUsername(),
                request.getEmail(),
                request.getFullName(),
                passwordEncoder.encode(request.getPassword()),
                Role.USER
        );
        User savedUser =    userRepository.save(user);

        String generateIban = IbanGenerator.generateBulgarianIban();
        BankAccount defaultAccount = new BankAccount(generateIban, Currency.BGN, savedUser);
        bankAccountRepository.save(defaultAccount);

        String jwtToken= jwtService.generateToken(savedUser);

        return new AuthResponse(
                jwtToken,
                savedUser.getUsername(),
                savedUser.getRole().name(),
                generateIban
        );
    }

    public AuthResponse login(LoginRequest request){
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getUsername(),
                        request.getPassword()
                )
        );

        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow();

        String jwtToken = jwtService.generateToken(user);

        String primaryIban = user.getAccounts().isEmpty()
                ? null
                : user.getAccounts().get(0).getIban();

        return new AuthResponse(
                jwtToken,
                user.getUsername(),
                user.getRole().name(),
                primaryIban
        );
    }

}
