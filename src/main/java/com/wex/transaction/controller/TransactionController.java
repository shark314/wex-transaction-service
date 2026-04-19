package com.wex.transaction.controller;

import com.wex.transaction.domain.PurchaseTransaction;
import com.wex.transaction.dto.ConvertedPurchaseResponse;
import com.wex.transaction.dto.TransactionRequest;
import com.wex.transaction.service.TransactionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @PostMapping
    public ResponseEntity<PurchaseTransaction> createTransaction(@Valid @RequestBody TransactionRequest request) {
        PurchaseTransaction saved = transactionService.storeTransaction(request);
        return new ResponseEntity<>(saved, HttpStatus.CREATED);
    }

    @GetMapping("/{id}/convert")
    public ResponseEntity<ConvertedPurchaseResponse> getConvertedTransaction(
            @PathVariable UUID id,
            @RequestParam String targetCurrency) {
        ConvertedPurchaseResponse response = transactionService.getConvertedTransaction(id, targetCurrency);
        return ResponseEntity.ok(response);
    }
}