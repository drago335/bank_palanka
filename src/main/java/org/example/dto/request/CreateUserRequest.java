package org.example.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
        @NotBlank(message = "Потребителско име е задължително")
        @Size(min = 3, max = 50, message = "Потребителско име трябва да е между 3 и 50 символа")
        String username,

        @NotBlank(message = "Пълното име е задължително")
        @Size(min = 2, max = 100, message = "Името трябва да е между 2 и 100 символа")
        String fullName,

        @NotBlank(message = "Имейл адресът е задължителен")
        @Email(message = "Невалиден формат на имейл адрес")
        String email
) {
}
