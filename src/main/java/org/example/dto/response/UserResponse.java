package org.example.dto.response;

import org.example.model.User;

import java.time.LocalDateTime;
import java.util.List;

public record UserResponse(
        Long id,
        String username,
        String fullName,
        String email,
        LocalDateTime createdAt,
        List<AccountResponse> accounts
) {
    public static UserResponse fromEntity(User user){
        List<AccountResponse> accountDtos = user.getAccounts().stream()
                .map(AccountResponse::fromEntity)
                .toList();

        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getEmail(),
                user.getCreatedAt(),
                accountDtos
        );
    }
}
