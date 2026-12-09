package org.example.service;

import org.example.dto.request.TransferRequest;
import org.example.dto.response.TransactionResponse;
import org.example.exception.InsufficientFundsException;
import org.example.model.BankAccount;
import org.example.model.Currency;
import org.example.model.PaymentTransaction;
import org.example.model.TransactionStatus;
import org.example.model.User;
import org.example.repository.BankAccountRepository;
import org.example.repository.PaymentTransactionRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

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

    private User ivan;
    private User maria;
    private BankAccount ivanAccount;
    private BankAccount mariaAccount;

    @BeforeEach
    void setUp() {
        ivan = new User();
        ivan.setUsername("ivan_ivanov");
        ivan.setFullName("Иван Иванов");

        maria = new User();
        maria.setUsername("maria_petrova");
        maria.setFullName("Мария Петрова");

        ivanAccount = new BankAccount();
        ivanAccount.setIban("BG10PLNK99990000000001");
        ivanAccount.setBalance(new BigDecimal("1000.00"));
        ivanAccount.setCurrency(Currency.BGN);
        ivanAccount.setUser(ivan);

        mariaAccount = new BankAccount();
        mariaAccount.setIban("BG20PLNK99990000000002");
        mariaAccount.setBalance(new BigDecimal("500.00"));
        mariaAccount.setCurrency(Currency.EUR);
        mariaAccount.setUser(maria);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void mockLoggedInUser(String username) {
        var auth = new UsernamePasswordAuthenticationToken(username, null, List.of());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @Test
    @DisplayName("Успешен превод с автоматично превалутиране от BGN към EUR")
    void transferMoney_SuccessWithCurrencyConversion() {
        // Arrange
        mockLoggedInUser("ivan_ivanov");
        TransferRequest request = new TransferRequest(
                ivanAccount.getIban(),
                mariaAccount.getIban(),
                new BigDecimal("100.00"),
                "Подарък в евро"
        );

        when(accountRepository.findByIbanWithLock(ivanAccount.getIban())).thenReturn(Optional.of(ivanAccount));
        when(accountRepository.findByIbanWithLock(mariaAccount.getIban())).thenReturn(Optional.of(mariaAccount));
        when(exchangeService.convert(new BigDecimal("100.00"), Currency.BGN, Currency.EUR))
                .thenReturn(new BigDecimal("51.13"));
        when(transactionRepository.save(any(PaymentTransaction.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        TransactionResponse response = paymentService.transferMoney(request);

        // Assert
        assertNotNull(response);
        assertEquals(TransactionStatus.SUCCESS, response.status());
        assertEquals(new BigDecimal("900.00"), ivanAccount.getBalance());
        assertEquals(new BigDecimal("551.13"), mariaAccount.getBalance());
        verify(accountRepository, times(2)).save(any(BankAccount.class));
        verify(transactionRepository, times(1)).save(any(PaymentTransaction.class));
    }

    @Test
    @DisplayName("IDOR защита: Блокира превод от чужда банкова сметка с AccessDeniedException")
    void transferMoney_ThrowsAccessDenied_WhenSenderAccountNotOwnedByLoggedUser() {
        // Arrange
        mockLoggedInUser("ivan_ivanov");
        TransferRequest request = new TransferRequest(
                mariaAccount.getIban(),
                ivanAccount.getIban(),
                new BigDecimal("50.00"),
                "Опит за кражба"
        );

        when(accountRepository.findByIbanWithLock(ivanAccount.getIban())).thenReturn(Optional.of(ivanAccount));
        when(accountRepository.findByIbanWithLock(mariaAccount.getIban())).thenReturn(Optional.of(mariaAccount));

        // Act & Assert
        assertThrows(AccessDeniedException.class, () -> paymentService.transferMoney(request));
        verify(accountRepository, never()).save(any());
        verify(transactionRepository, never()).save(any());
    }

    @Test
    @DisplayName("Грешка при недостатъчна наличност и запис в одит лога")
    void transferMoney_ThrowsInsufficientFunds_AndLogsAudit() {
        // Arrange
        mockLoggedInUser("ivan_ivanov");
        TransferRequest request = new TransferRequest(
                ivanAccount.getIban(),
                mariaAccount.getIban(),
                new BigDecimal("5000.00"),
                "Твърде голям превод"
        );

        when(accountRepository.findByIbanWithLock(ivanAccount.getIban())).thenReturn(Optional.of(ivanAccount));
        when(accountRepository.findByIbanWithLock(mariaAccount.getIban())).thenReturn(Optional.of(mariaAccount));

        // Act & Assert
        assertThrows(InsufficientFundsException.class, () -> paymentService.transferMoney(request));
        verify(auditService, times(1)).logFailedTransaction(
                eq(ivanAccount.getIban()),
                eq(mariaAccount.getIban()),
                eq(new BigDecimal("5000.00")),
                any(),
                eq("Твърде голям превод"),
                anyString()
        );
        verify(accountRepository, never()).save(any());
    }

    @Test
    @DisplayName("Грешка при превод към същата сметка")
    void transferMoney_ThrowsIllegalArgument_WhenSameIban() {
        TransferRequest request = new TransferRequest(
                ivanAccount.getIban(),
                ivanAccount.getIban(),
                new BigDecimal("10.00"),
                "Към себе си"
        );

        assertThrows(IllegalArgumentException.class, () -> paymentService.transferMoney(request));
        verifyNoInteractions(accountRepository);
    }

    @Test
    @DisplayName("IDOR защита: Блокира преглед на историята на чужда сметка")
    void getTransactionHistory_ThrowsAccessDenied_WhenNotOwner() {
        mockLoggedInUser("ivan_ivanov");
        when(accountRepository.findByIban(mariaAccount.getIban())).thenReturn(Optional.of(mariaAccount));

        assertThrows(AccessDeniedException.class, () -> paymentService.getTransactionHistory(mariaAccount.getIban()));
        verifyNoInteractions(transactionRepository);
    }
}