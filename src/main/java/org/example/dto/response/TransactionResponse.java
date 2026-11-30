package org.example.dto.response;

import org.example.model.Currency;
import org.example.model.PaymentTransaction;
import org.example.model.TransactionStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransactionResponse(
        Long id,
        String senderIban,
        String recipientIban,
        BigDecimal amount,
        Currency currency,
        String description,
        TransactionStatus status,
        LocalDateTime timestamp,
        String errorMessage
) {
    public static TransactionResponse fromEntity(PaymentTransaction tx){
        return new TransactionResponse(
                tx.getId(),
                tx.getSenderIban(),
                tx.getRecipientIban(),
                tx.getAmount(),
                tx.getCurrency(),
                tx.getDescription(),
                tx.getStatus(),
                tx.getTimestamp(),
                tx.getErrorMessage()
        );
    }
}
