package org.example.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.example.dto.response.TransactionResponse;
import org.example.model.PaymentTransaction;
import org.example.model.TransactionStatus;
import org.example.service.AdminAuditService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Admin & Audit", description = "Административни операции и преглед на одит логове (само за ADMIN)")
public class AdminController {

    private final AdminAuditService adminAuditService;

    public AdminController(AdminAuditService adminAuditService) {
        this.adminAuditService = adminAuditService;
    }

    @GetMapping("/transactions/failed")
    @Operation(summary = "Одит лог на неуспешни преводи", description = "Връща всички неуспешни транзакции заедно с причинита за грешката.")
    public ResponseEntity<List<PaymentTransaction>> getFailedTransaction() {
        return ResponseEntity.ok(adminAuditService.getFailedTransactionsAudit());
    }

    @GetMapping("/transactions")
    @Operation(summary = "Всички транзакции в системата", description = "Пълен списък на всички преводи в банката.")
    public ResponseEntity<List<TransactionResponse>> getAllTransactions() {
        return ResponseEntity.ok(adminAuditService.getAllTransactions());
    }

    @PatchMapping("/users/{username}/promote")
    @Operation(summary = "Повишаване на потребител в ADMIN")
    public ResponseEntity promoteToAdmin(@PathVariable String username)  {
        String message = adminAuditService.promoteUserToAdmin(username);
        return ResponseEntity.ok(Map.of("message",message));
    }
}

