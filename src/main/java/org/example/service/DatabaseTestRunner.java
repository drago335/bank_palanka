package org.example.service;

import org.example.dto.request.CreateAccountRequest;
import org.example.dto.request.CreateUserRequest;
import org.example.dto.response.AccountResponse;
import org.example.dto.response.UserResponse;
import org.example.model.Currency;
import org.example.model.PaymentTransaction;
import org.example.model.Role;
import org.example.model.User;
import org.example.repository.PaymentTransactionRepository;
import org.example.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class DatabaseTestRunner implements CommandLineRunner {

    private final UserRepository userRepository;
    private final UserService userService;
    private final AccountService accountService;


    public DatabaseTestRunner(UserRepository userRepository,
                              UserService userService,
                              AccountService accountService
                              ) {
        this.userRepository = userRepository;
        this.userService = userService;
        this.accountService = accountService;

    }

    @Override
    public void run(String... args) {
        if(userRepository.count() == 0){
            UserResponse ivan = userService.createUser(
                    new CreateUserRequest(
                            "ivan_ivanov",
                            "Иван Иванов",
                            "ivan@example.com"
                            )
            );
            UserResponse maria = userService.createUser(
                    new CreateUserRequest("maria_petrova", "Мария Петрова", "maria@example.com")
            );

            AccountResponse ivanBgn = accountService.createAccount(
                    new CreateAccountRequest(ivan.id(), Currency.BGN, new BigDecimal("1000.00"))
            );
            AccountResponse mariaEur = accountService.createAccount(
                    new CreateAccountRequest(maria.id(), Currency.EUR, new BigDecimal("500.00"))
            );

            System.out.println("==================================================================");
            System.out.println("Palanka Bank Seed Data:");
            System.out.println("Иван Иванов(BGN): " + ivanBgn.iban() + " | Баланс: " + ivanBgn.balance() + " BGN");
            System.out.println("Мария Петрова (EUR): " + mariaEur.iban() + " | Баланс: " + mariaEur.balance() + "EUR");
            System.out.println("==================================================================");
        }
    }
}
