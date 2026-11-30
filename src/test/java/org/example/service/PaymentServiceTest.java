package org.example.service;

import org.example.dto.request.TransferRequest;
import org.example.dto.response.TransactionResponse;
import org.example.exception.AccountNotFoundException;
import org.example.exception.InsufficientFundsException;
import org.example.exception.UserNotFoundException;
import org.example.model.*;
import org.example.repository.BankAccountRepository;
import org.example.repository.PaymentTransactionRepository;
import org.example.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PaymentServiceTest {

    @Mock
    private BankAccountRepository accountRepository;

    @Mock
    private PaymentTransactionRepository transactionRepository;

    @Mock
    private TransactionAuditService auditService;

    @Mock
    private CurrencyExchangeService exchangeService;

    @InjectMocks
    private PaymentService paymentService;

    private static final String SENDER_IBAN = "BG80PLNK99991111111111";
    private static final String RECIPIENT_IBAN = "BG80PLNK99992222222222";

    private BankAccount senderAccount;
    private BankAccount recipientAccount;

    @BeforeEach
    void setUp() {
        User ivan = new User("ivan_ivanov", "Иван Иванов", "ivan@example.com");
        ivan.setId(1L);
        senderAccount = new BankAccount(SENDER_IBAN, Currency.BGN, ivan);
        senderAccount.setId(10L);
        senderAccount.setBalance(new BigDecimal("1000.00"));

        User maria = new User("maria_petrova", "Мария Петрова", "maria@example.com");
        maria.setId(2L);
        recipientAccount = new BankAccount(RECIPIENT_IBAN, Currency.BGN, maria);
        recipientAccount.setId(20L);
        recipientAccount.setBalance(new BigDecimal("300.00"));
    }

    @Test
    void testSuccessfulSameCurrencyTransfer() {
        BigDecimal transferAmount = new BigDecimal("250.00");
        TransferRequest request = new TransferRequest(SENDER_IBAN, RECIPIENT_IBAN, transferAmount, "Наем");

        when(accountRepository.findByIbanWithLock(SENDER_IBAN)).thenReturn(Optional.of(senderAccount));
        when(accountRepository.findByIbanWithLock(RECIPIENT_IBAN)).thenReturn(Optional.of(recipientAccount));
        when(exchangeService.convert(transferAmount, Currency.BGN, Currency.BGN)).thenReturn(transferAmount);
        when(transactionRepository.save(any(PaymentTransaction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TransactionResponse response = paymentService.transferMoney(request);

        assertNotNull(response);
        assertEquals(TransactionStatus.SUCCESS, response.status());
        assertEquals(SENDER_IBAN, response.senderIban());
        assertEquals(RECIPIENT_IBAN, response.recipientIban());
        assertEquals(new BigDecimal("750.00"), senderAccount.getBalance());
        assertEquals(new BigDecimal("550.00"), recipientAccount.getBalance());

        verify(accountRepository, times(1)).save(senderAccount);
        verify(accountRepository, times(1)).save(recipientAccount);
        verify(transactionRepository, times(1)).save(any(PaymentTransaction.class));
        verifyNoInteractions(auditService);
    }

    @Test
    void testSuccessfulCrossCurrencyTransfer() {
        recipientAccount.setCurrency(Currency.EUR);
        BigDecimal transferAmount = new BigDecimal("195.58");
        BigDecimal convertedAmount = new BigDecimal("100.00");
        TransferRequest request = new TransferRequest(SENDER_IBAN, RECIPIENT_IBAN, transferAmount, "Превод в евро");

        when(accountRepository.findByIbanWithLock(SENDER_IBAN)).thenReturn(Optional.of(senderAccount));
        when(accountRepository.findByIbanWithLock(RECIPIENT_IBAN)).thenReturn(Optional.of(recipientAccount));
        when(exchangeService.convert(transferAmount, Currency.BGN, Currency.EUR)).thenReturn(convertedAmount);
        when(transactionRepository.save(any(PaymentTransaction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TransactionResponse response = paymentService.transferMoney(request);

        assertNotNull(response);
        assertEquals(TransactionStatus.SUCCESS, response.status());
        assertEquals(Currency.BGN, response.currency());
        assertEquals(new BigDecimal("804.42"), senderAccount.getBalance());
        assertEquals(new BigDecimal("400.00"), recipientAccount.getBalance());
    }

    @Test
    void testTransferThrowsExceptionWhenInsufficientFunds() {
        BigDecimal transferAmount = new BigDecimal("1500.00");
        TransferRequest request = new TransferRequest(SENDER_IBAN, RECIPIENT_IBAN, transferAmount, "Голяма покупка");

        when(accountRepository.findByIbanWithLock(SENDER_IBAN)).thenReturn(Optional.of(senderAccount));
        when(accountRepository.findByIbanWithLock(RECIPIENT_IBAN)).thenReturn(Optional.of(recipientAccount));

        assertThrows(
                InsufficientFundsException.class,
                () -> paymentService.transferMoney(request)
        );

        assertEquals(new BigDecimal("1000.00"), senderAccount.getBalance());
        assertEquals(new BigDecimal("300.00"), recipientAccount.getBalance());

        verify(auditService, times(1)).logFailedTransaction(
                eq(SENDER_IBAN),
                eq(RECIPIENT_IBAN),
                eq(transferAmount),
                eq(Currency.BGN),
                eq("Голяма покупка"),
                anyString()
        );
        verify(accountRepository, never()).save(any());
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void testTransferThrowsExceptionWhenAccountNotFound() {
        TransferRequest request = new TransferRequest(SENDER_IBAN, RECIPIENT_IBAN, new BigDecimal("100.00"), "Тест");

        when(accountRepository.findByIbanWithLock(SENDER_IBAN)).thenReturn(Optional.of(senderAccount));
        when(accountRepository.findByIbanWithLock(RECIPIENT_IBAN)).thenReturn(Optional.empty());

        assertThrows(
                AccountNotFoundException.class,
                () -> paymentService.transferMoney(request)
        );

        verify(accountRepository, never()).save(any());
    }

    @Test
    void testTransferThrowsExceptionWhenSameIban() {
        TransferRequest request = new TransferRequest(SENDER_IBAN, SENDER_IBAN, new BigDecimal("100.00"), "Към себе си");

        assertThrows(
                IllegalArgumentException.class,
                () -> paymentService.transferMoney(request)
        );

        verifyNoInteractions(accountRepository, transactionRepository, auditService, exchangeService);
    }

}
