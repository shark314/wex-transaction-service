package com.wex.transaction;

import com.wex.transaction.domain.PurchaseTransaction;
import com.wex.transaction.dto.ConvertedPurchaseResponse;
import com.wex.transaction.dto.TransactionRequest;
import com.wex.transaction.dto.TreasuryApiResponse;
import com.wex.transaction.exception.CurrencyConversionException;
import com.wex.transaction.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class ModelCoverageTest {

    @Test
    void purchaseTransactionConstructorsAndAccessorsWork() {
        PurchaseTransaction empty = new PurchaseTransaction();
        assertNull(empty.getId());
        assertNull(empty.getDescription());
        assertNull(empty.getTransactionDate());
        assertNull(empty.getAmountUsd());

        UUID id = UUID.randomUUID();
        LocalDate transactionDate = LocalDate.of(2024, 1, 10);
        BigDecimal amount = new BigDecimal("42.10");

        empty.setId(id);
        empty.setDescription("Hotel");
        empty.setTransactionDate(transactionDate);
        empty.setAmountUsd(amount);

        assertEquals(id, empty.getId());
        assertEquals("Hotel", empty.getDescription());
        assertEquals(transactionDate, empty.getTransactionDate());
        assertEquals(amount, empty.getAmountUsd());

        PurchaseTransaction constructed = new PurchaseTransaction(id, "Taxi", transactionDate, amount);
        assertEquals(id, constructed.getId());
        assertEquals("Taxi", constructed.getDescription());
        assertEquals(transactionDate, constructed.getTransactionDate());
        assertEquals(amount, constructed.getAmountUsd());
    }

    @Test
    void recordAccessorsExposeProvidedValues() {
        LocalDate transactionDate = LocalDate.of(2024, 2, 1);
        TransactionRequest request = new TransactionRequest("Lunch", transactionDate, new BigDecimal("18.75"));
        assertEquals("Lunch", request.description());
        assertEquals(transactionDate, request.transactionDate());
        assertEquals(new BigDecimal("18.75"), request.amountUsd());

        UUID id = UUID.randomUUID();
        ConvertedPurchaseResponse converted = new ConvertedPurchaseResponse(
                id,
                "Lunch",
                transactionDate,
                new BigDecimal("18.75"),
                new BigDecimal("1.352"),
                new BigDecimal("25.35"),
                "Canada-Dollar"
        );
        assertEquals(id, converted.id());
        assertEquals("Lunch", converted.description());
        assertEquals(transactionDate, converted.transactionDate());
        assertEquals(new BigDecimal("18.75"), converted.originalAmountUsd());
        assertEquals(new BigDecimal("1.352"), converted.exchangeRate());
        assertEquals(new BigDecimal("25.35"), converted.convertedAmount());
        assertEquals("Canada-Dollar", converted.targetCurrency());

        TreasuryApiResponse.ExchangeRateData rateData =
                new TreasuryApiResponse.ExchangeRateData("2024-01-31", new BigDecimal("1.352"), "Canada-Dollar");
        TreasuryApiResponse treasuryApiResponse = new TreasuryApiResponse(List.of(rateData));
        assertEquals("2024-01-31", rateData.recordDate());
        assertEquals(new BigDecimal("1.352"), rateData.exchangeRate());
        assertEquals("Canada-Dollar", rateData.countryCurrencyDesc());
        assertEquals(List.of(rateData), treasuryApiResponse.data());
    }

    @Test
    void customExceptionsPreserveMessagesAndCauses() {
        IllegalStateException cause = new IllegalStateException("timeout");
        CurrencyConversionException conversionException =
                new CurrencyConversionException("Conversion failed", cause);

        assertEquals("Conversion failed", conversionException.getMessage());
        assertSame(cause, conversionException.getCause());

        CurrencyConversionException messageOnly = new CurrencyConversionException("Bad request");
        assertEquals("Bad request", messageOnly.getMessage());

        ResourceNotFoundException notFoundException = new ResourceNotFoundException("Missing");
        assertEquals("Missing", notFoundException.getMessage());
    }
}
