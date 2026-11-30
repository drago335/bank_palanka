package org.example.dto.response;

import org.example.model.BankAccount;
import org.example.model.Currency;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AccountResponse(
        Long id,
        String iban,
        BigDecimal balance,
        Currency currency,
        String ownerFullName,
        LocalDateTime createdAt
) {
    public static AccountResponse fromEntity(BankAccount account){
        return new AccountResponse(
                account.getId(),
                account.getIban(),
                account.getBalance(),
                account.getCurrency(),
                account.getUser().getFullName(),
                account.getCreatedAt()
        );
    }
}
