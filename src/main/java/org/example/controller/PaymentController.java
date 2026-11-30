package org.example.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.example.dto.request.TransferRequest;
import org.example.dto.response.TransactionResponse;
import org.example.model.PaymentTransaction;
import org.example.service.PaymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/payments")
@Tag(name = "Payments", description = "IBAN-to-IBAN money transfers and transaction history")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService){
        this.paymentService = paymentService;
    }

    @PostMapping("/transfer")
    @Operation(summary = "Execute an IBAN transfer", description = "Transfers funds between two IBAN accounts with automatic currency conversion and deadlock protection")
    public ResponseEntity<TransactionResponse> transferMoney(@Valid @RequestBody TransferRequest request){
        TransactionResponse response = paymentService.transferMoney(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/history/{iban}")
    @Operation(summary = "Get transaction history by IBAN", description = "Return all incoming and outgoing transaction for a given IBAN ordered by timestamp descending")
    public ResponseEntity<List<TransactionResponse>> getTransactionHistory(@PathVariable String iban){
        return ResponseEntity.ok(paymentService.getTransactionHistory(iban));

    }

}
