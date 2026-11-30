package org.example.dto.request;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record TransferRequest(
        @NotBlank(message = "IBAN на наредителя е задължителен")
        @Pattern(regexp = "^[A-Z]{2}[0-9]{2}[A-Z0-9]{11,30}$",message = "Невалиден формат на IBAN на наредителя")
        String senderIban,

        @NotBlank(message = "IBAN на получателя е задължителен")
        @Pattern(regexp = "^[A-Z]{2}[0-9]{2}[A-Z0-9]{11,30}$",message = "Невалиден формат на IBAN на получателя")
        String recipientIban,

        @NotNull(message = "Сумата за превод е задължителна")
        @Positive(message = "Сумата за превод трябва да бъде по-голяма от нула")
        BigDecimal amount,

        @Size(max = 255,message = "Основанието не може да надвишава 255 символа")
        String description
) {
}

