package org.example.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import org.example.model.Currency;

import java.math.BigDecimal;

public record CreateAccountRequest(
        @NotNull(message = "ID на потребителя е задължително")
        Long UserId,

        @NotNull(message = "Валутата на сметката е задължителна")
        Currency currency,

        @PositiveOrZero(message = "Началаният баланс не може да бъде отрицателен")
        BigDecimal initialBalance
) {
}
