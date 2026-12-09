package org.example.service;

import org.example.exception.UserNotFoundException;
import org.example.model.Currency;
import org.example.model.PaymentTransaction;
import org.example.model.Role;
import org.example.model.TransactionStatus;
import org.example.model.User;
import org.example.repository.PaymentTransactionRepository;
import org.example.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminAuditServiceTest {

    @Mock
    private PaymentTransactionRepository transactionRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AdminAuditService adminAuditService;

    @Test
    @DisplayName("Връща одит лог само с неуспешните транзакции")
    void getFailedTransactionsAudit_ReturnsOnlyFailed() {
        PaymentTransaction failedTx = new PaymentTransaction(
                "BG10PLNK99990000000001",
                "BG20PLNK99990000000002",
                new BigDecimal("5000.00"),
                Currency.BGN,
                "Тест",
                TransactionStatus.FAILED
        );
        failedTx.setErrorMessage("Недостатъчна наличност");

        when(transactionRepository.findAllByStatusOrderByTimestampDesc(TransactionStatus.FAILED))
                .thenReturn(List.of(failedTx));

        List<PaymentTransaction> result = adminAuditService.getFailedTransactionsAudit();

        assertEquals(1, result.size());
        assertEquals(TransactionStatus.FAILED, result.get(0).getStatus());
        assertEquals("Недостатъчна наличност", result.get(0).getErrorMessage());
    }

    @Test
    @DisplayName("Повишава ролята на потребител от USER на ADMIN")
    void promoteUserToAdmin_Success() {
        User user = new User("ivan_ivanov", "ivan@example.com", "Иван Иванов", "pass", Role.USER);
        when(userRepository.findByUsername("ivan_ivanov")).thenReturn(Optional.of(user));

        String result = adminAuditService.promoteUserToAdmin("ivan_ivanov");

        assertEquals(Role.ADMIN, user.getRole());
        assertTrue(result.contains("ADMIN"));
        verify(userRepository, times(1)).save(user);
    }

    @Test
    @DisplayName("Хвърля UserNotFoundException при несъществуващ потребител")
    void promoteUserToAdmin_ThrowsWhenUserNotFound() {
        when(userRepository.findByUsername("missing")).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> adminAuditService.promoteUserToAdmin("missing"));
        verify(userRepository, never()).save(any());
    }
}
