package com.wex.transaction.service;

import com.wex.transaction.domain.PurchaseTransaction;
import com.wex.transaction.dto.ConvertedPurchaseResponse;
import com.wex.transaction.dto.TransactionRequest;
import com.wex.transaction.exception.ResourceNotFoundException;
import com.wex.transaction.repository.TransactionRepository;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

@Service
public class TransactionService {

    private final TransactionRepository repository;
    private final ExchangeRateService exchangeRateService;

    public TransactionService(TransactionRepository repository, ExchangeRateService exchangeRateService) {
        this.repository = repository;
        this.exchangeRateService = exchangeRateService;
    }

    public PurchaseTransaction storeTransaction(TransactionRequest request) {
        BigDecimal roundedAmount = request.amountUsd().setScale(2, RoundingMode.HALF_UP);

        PurchaseTransaction transaction = PurchaseTransaction.builder()
                .description(request.description())
                .transactionDate(request.transactionDate())
                .amountUsd(roundedAmount)
                .build();

        return repository.save(transaction);
    }

    public ConvertedPurchaseResponse getConvertedTransaction(@NonNull UUID id, String targetCurrency) {
        PurchaseTransaction transaction = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found for ID: " + id));

        BigDecimal exchangeRate = exchangeRateService.getExchangeRate(transaction.getTransactionDate(), targetCurrency);

        BigDecimal convertedAmount = transaction.getAmountUsd()
                .multiply(exchangeRate)
                .setScale(2, RoundingMode.HALF_UP);

        return new ConvertedPurchaseResponse(
                transaction.getId(),
                transaction.getDescription(),
                transaction.getTransactionDate(),
                transaction.getAmountUsd(),
                exchangeRate,
                convertedAmount,
                targetCurrency
        );
    }
}