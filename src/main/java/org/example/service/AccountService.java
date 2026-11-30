package org.example.service;

import org.example.dto.request.CreateAccountRequest;
import org.example.dto.response.AccountResponse;
import org.example.exception.AccountNotFoundException;
import org.example.exception.UserNotFoundException;
import org.example.model.BankAccount;
import org.example.model.User;
import org.example.repository.BankAccountRepository;
import org.example.repository.UserRepository;
import org.example.util.IbanGenerator;
import org.springframework.stereotype.Repository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class AccountService {

    private final BankAccountRepository accountRepository;
    private final UserRepository userRepository;

    public AccountService(BankAccountRepository accountRepository, UserRepository userRepository) {
        this.accountRepository = accountRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public AccountResponse createAccount(CreateAccountRequest request){
        User user = userRepository.findById(request.UserId())
                .orElseThrow(() -> new UserNotFoundException("Потребител с ID: " + request.UserId() + " не беше намерен."));

        String iban;
        do{
            iban = IbanGenerator.generateBulgarianIban();
        }while(accountRepository.existsByIban(iban));

        BankAccount account = new BankAccount(iban, request.currency(), user);
        if(request.initialBalance() != null){
            account.setBalance(request.initialBalance());
        }

        BankAccount savedAccount = accountRepository.save(account);
        return AccountResponse.fromEntity(savedAccount);
    }

    @Transactional(readOnly = true)
    public AccountResponse getAccountByIban(String iban){
        BankAccount account = accountRepository.findByIban(iban)
                .orElseThrow(() -> new AccountNotFoundException("Сметката с IBAN: " + iban + " не беше намерена."));
        return AccountResponse.fromEntity(account);
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> getAccountsByUserId(Long userId){
        if(!userRepository.existsById(userId)) {
            throw new UserNotFoundException("Потребител с ID " + userId + " не беше намерен.");
        }
        return accountRepository.findAllByUserId(userId).stream()
                .map(AccountResponse::fromEntity)
                .toList();
    }
}
