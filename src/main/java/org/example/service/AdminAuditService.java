package org.example.service;

import org.example.dto.response.TransactionResponse;
import org.example.exception.UserNotFoundException;
import org.example.model.PaymentTransaction;
import org.example.model.Role;
import org.example.model.TransactionStatus;
import org.example.model.User;
import org.example.repository.PaymentTransactionRepository;
import org.example.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AdminAuditService {

    private final PaymentTransactionRepository transactionRepository;
    private final UserRepository userRepository;

    public AdminAuditService(PaymentTransactionRepository transactionRepository, UserRepository userRepository) {
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<PaymentTransaction> getFailedTransactionsAudit() {
        return transactionRepository.findAllByStatusOrderByTimestampDesc(TransactionStatus.FAILED);
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> getAllTransactions(){
        return transactionRepository.findAllByOrderByTimestampDesc().stream()
                .map(TransactionResponse::fromEntity)
                .toList();
    }

    @Transactional
    public String promoteUserToAdmin(String username){
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UserNotFoundException("Потребител с име " + username + " не беше намерен"));
        user.setRole(Role.ADMIN);
        userRepository.save(user);
        return "Потребител " + username + " вече има права ADMIN.";
    }
}
