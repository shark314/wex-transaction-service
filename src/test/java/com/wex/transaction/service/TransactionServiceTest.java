package com.wex.transaction.service;

import com.wex.transaction.domain.PurchaseTransaction;
import com.wex.transaction.dto.ConvertedPurchaseResponse;
import com.wex.transaction.dto.TransactionRequest;
import com.wex.transaction.exception.ResourceNotFoundException;
import com.wex.transaction.repository.TransactionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private TransactionRepository repository;

    @Mock
    private ExchangeRateService exchangeRateService;

    @InjectMocks
    private TransactionService transactionService;

    @Test
    void storeTransactionRoundsAmountAndPersistsFields() {
        TransactionRequest request = new TransactionRequest(
                "Office Supplies",
                LocalDate.of(2024, 3, 21),
                new BigDecimal("123.455")
        );

        PurchaseTransaction saved = new PurchaseTransaction(
                UUID.randomUUID(),
                request.description(),
                request.transactionDate(),
                new BigDecimal("123.46")
        );

        when(repository.save(any(PurchaseTransaction.class))).thenReturn(saved);

        PurchaseTransaction result = transactionService.storeTransaction(request);

        ArgumentCaptor<PurchaseTransaction> transactionCaptor = ArgumentCaptor.forClass(PurchaseTransaction.class);
        verify(repository).save(transactionCaptor.capture());

        PurchaseTransaction persisted = transactionCaptor.getValue();
        assertEquals("Office Supplies", persisted.getDescription());
        assertEquals(LocalDate.of(2024, 3, 21), persisted.getTransactionDate());
        assertEquals(new BigDecimal("123.46"), persisted.getAmountUsd());
        assertEquals(saved, result);
    }

    @Test
    void getConvertedTransactionReturnsRoundedConvertedResponse() {
        UUID transactionId = UUID.randomUUID();
        PurchaseTransaction transaction = new PurchaseTransaction(
                transactionId,
                "Conference Fee",
                LocalDate.of(2024, 2, 10),
                new BigDecimal("25.55")
        );

        when(repository.findById(transactionId)).thenReturn(Optional.of(transaction));
        when(exchangeRateService.getExchangeRate(transaction.getTransactionDate(), "Canada-Dollar"))
                .thenReturn(new BigDecimal("1.352"));

        ConvertedPurchaseResponse response = transactionService.getConvertedTransaction(transactionId, "Canada-Dollar");

        assertEquals(transactionId, response.id());
        assertEquals("Conference Fee", response.description());
        assertEquals(LocalDate.of(2024, 2, 10), response.transactionDate());
        assertEquals(new BigDecimal("25.55"), response.originalAmountUsd());
        assertEquals(new BigDecimal("1.352"), response.exchangeRate());
        assertEquals(new BigDecimal("34.54"), response.convertedAmount());
        assertEquals("Canada-Dollar", response.targetCurrency());
    }

    @Test
    void getConvertedTransactionThrowsWhenTransactionDoesNotExist() {
        UUID transactionId = UUID.randomUUID();
        when(repository.findById(transactionId)).thenReturn(Optional.empty());

        ResourceNotFoundException ex = assertThrows(
                ResourceNotFoundException.class,
                () -> transactionService.getConvertedTransaction(transactionId, "Canada-Dollar")
        );

        assertEquals("Transaction not found for ID: " + transactionId, ex.getMessage());
    }
}
