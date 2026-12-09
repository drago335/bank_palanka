package org.example.service;

import org.example.dto.request.TransferRequest;
import org.example.dto.response.TransactionResponse;
import org.example.exception.AccountNotFoundException;
import org.example.exception.InsufficientFundsException;
import org.example.exception.UserNotFoundException;
import org.example.model.BankAccount;
import org.example.model.PaymentTransaction;
import org.example.model.TransactionStatus;
import org.example.model.User;
import org.example.repository.BankAccountRepository;
import org.example.repository.PaymentTransactionRepository;
import org.example.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class PaymentService {

    private final BankAccountRepository accountRepository;
    private final PaymentTransactionRepository transactionRepository;
    private final TransactionAuditService auditService;
    private final CurrencyExchangeService exchangeService;

    public PaymentService(
            BankAccountRepository accountRepository,
            PaymentTransactionRepository transactionRepository,
            TransactionAuditService auditService,
            CurrencyExchangeService exchangeService) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.auditService = auditService;
        this.exchangeService = exchangeService;
    }

    @Transactional
    public TransactionResponse transferMoney(TransferRequest request){
        String senderIban = request.senderIban().trim().toUpperCase();
        String recipientIban = request.recipientIban().trim().toUpperCase();
        BigDecimal amount = request.amount();

        if(senderIban.equals(recipientIban)){
            throw new IllegalArgumentException("Не можете да извършите превод към същата банкова сметка.");
        }

        String firstIban = senderIban.compareTo(recipientIban) < 0 ? senderIban : recipientIban;
        String secondIban = senderIban.compareTo(recipientIban) <0 ? recipientIban : senderIban;

        BankAccount firstAccount = accountRepository.findByIbanWithLock(firstIban)
                .orElseThrow(() -> new AccountNotFoundException("Банковата сметка с IBAN " +  firstIban + " не беше намерена."));
        BankAccount secondAccount = accountRepository.findByIbanWithLock(secondIban)
                .orElseThrow(() -> new AccountNotFoundException("Банковата сметка с IBAN " + secondIban + " не беше намерена."));

        BankAccount senderAccount = senderIban.equals(firstIban) ? firstAccount : secondAccount;
        BankAccount recipientAccount = recipientIban.equals(firstIban) ? firstAccount : secondAccount;

        String currentUsername = SecurityContextHolder.getContext().getAuthentication().getName();
        if (!senderAccount.getUser().getUsername().equals(currentUsername)) {
            throw new AccessDeniedException("Нямате права да нареждате преводи от чужда банкова сметка!");
        }

        if (senderAccount.getBalance().compareTo(amount) < 0){
            String errorMsg = "Недостатъчна наличност по сметка " + senderIban + ". Наличен баланс: " +
                    senderAccount.getBalance() + " " + senderAccount.getCurrency();
            auditService.logFailedTransaction(
                    senderIban,
                    recipientIban,
                    amount,
                    secondAccount.getCurrency(),
                    request.description(),
                    errorMsg
            );
            throw new InsufficientFundsException(errorMsg);
        }

        BigDecimal amountToCredit = exchangeService.convert(
                amount,
                senderAccount.getCurrency(),
                recipientAccount.getCurrency()
        );

        senderAccount.setBalance(senderAccount.getBalance().subtract(amount));
        recipientAccount.setBalance(recipientAccount.getBalance().add(amountToCredit));

        accountRepository.save(senderAccount);
        accountRepository.save(recipientAccount);

        PaymentTransaction transaction = new PaymentTransaction(
                senderIban,
                recipientIban,
                amount,
                senderAccount.getCurrency(),
                request.description(),
                TransactionStatus.SUCCESS
        );

        PaymentTransaction savedTransaction = transactionRepository.save(transaction);
        return TransactionResponse.fromEntity(savedTransaction);
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> getTransactionHistory(String iban){
        String normalizedIban = iban.trim().toUpperCase();
        BankAccount account = accountRepository.findByIban(normalizedIban)
                .orElseThrow(() -> new AccountNotFoundException("Банкова сметка с IBAN " + normalizedIban + " не беше намерена."));

        String currentUsername = SecurityContextHolder.getContext().getAuthentication().getName();
        if (!account.getUser().getUsername().equals(currentUsername)) {
            throw new AccessDeniedException("Нямате права да преглеждате историята на чужда банкова сметка!");
        }

        return transactionRepository.findAllBySenderIbanOrRecipientIbanOrderByTimestampDesc(normalizedIban, normalizedIban).stream()
                .map(TransactionResponse::fromEntity)
                .toList();
    }
}
