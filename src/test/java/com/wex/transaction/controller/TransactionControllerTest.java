package com.wex.transaction.controller;
import com.wex.transaction.domain.PurchaseTransaction;
import com.wex.transaction.dto.ConvertedPurchaseResponse;
import com.wex.transaction.dto.TransactionRequest;
import com.wex.transaction.exception.CurrencyConversionException;
import com.wex.transaction.exception.GlobalExceptionHandler;
import com.wex.transaction.exception.ResourceNotFoundException;
import com.wex.transaction.service.TransactionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class TransactionControllerTest {

    @Mock
    private TransactionService transactionService;

    private MockMvc mockMvc;
    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders
                .standaloneSetup(new TransactionController(transactionService), new H2ConsoleRedirectController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void createTransactionReturnsCreatedTransaction() throws Exception {
        UUID id = UUID.randomUUID();
        PurchaseTransaction saved = new PurchaseTransaction(
                id,
                "Office Supplies",
                LocalDate.of(2024, 3, 21),
                new BigDecimal("150.46")
        );

        when(transactionService.storeTransaction(any(TransactionRequest.class))).thenReturn(saved);

        mockMvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "description": "Office Supplies",
                                  "transactionDate": "2024-03-21",
                                  "amountUsd": 150.455
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.description").value("Office Supplies"))
                .andExpect(jsonPath("$.transactionDate").value("2024-03-21"))
                .andExpect(jsonPath("$.amountUsd").value(150.46));
    }

    @Test
    void createTransactionReturnsValidationErrorsForInvalidPayload() throws Exception {
        mockMvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "description": "",
                                  "transactionDate": "2999-01-01",
                                  "amountUsd": -1
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.description").value("Description is required"))
                .andExpect(jsonPath("$.transactionDate").value("Transaction date cannot be in the future"))
                .andExpect(jsonPath("$.amountUsd").value("Amount must be positive"));
    }

    @Test
    void getConvertedTransactionReturnsConvertedPayload() throws Exception {
        UUID id = UUID.randomUUID();
        ConvertedPurchaseResponse response = new ConvertedPurchaseResponse(
                id,
                "Conference Fee",
                LocalDate.of(2024, 2, 10),
                new BigDecimal("25.55"),
                new BigDecimal("1.352"),
                new BigDecimal("34.55"),
                "Canada-Dollar"
        );

        when(transactionService.getConvertedTransaction(id, "Canada-Dollar")).thenReturn(response);

        mockMvc.perform(get("/api/transactions/{id}/convert", id)
                        .param("targetCurrency", "Canada-Dollar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.description").value("Conference Fee"))
                .andExpect(jsonPath("$.transactionDate").value("2024-02-10"))
                .andExpect(jsonPath("$.originalAmountUsd").value(25.55))
                .andExpect(jsonPath("$.exchangeRate").value(1.352))
                .andExpect(jsonPath("$.convertedAmount").value(34.55))
                .andExpect(jsonPath("$.targetCurrency").value("Canada-Dollar"));
    }

    @Test
    void getConvertedTransactionReturnsBadRequestWhenConversionFails() throws Exception {
        UUID id = UUID.randomUUID();
        when(transactionService.getConvertedTransaction(eq(id), eq("Canada-Dollar")))
                .thenThrow(new CurrencyConversionException("No exchange rate available"));

        mockMvc.perform(get("/api/transactions/{id}/convert", id)
                        .param("targetCurrency", "Canada-Dollar"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("No exchange rate available"));
    }

    @Test
    void getConvertedTransactionReturnsNotFoundWhenTransactionIsMissing() throws Exception {
        UUID id = UUID.randomUUID();
        when(transactionService.getConvertedTransaction(eq(id), eq("Canada-Dollar")))
                .thenThrow(new ResourceNotFoundException("Transaction not found"));

        mockMvc.perform(get("/api/transactions/{id}/convert", id)
                        .param("targetCurrency", "Canada-Dollar"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Transaction not found"));
    }

    @Test
    void h2ConsoleEndpointRedirectsToTrailingSlash() throws Exception {
        mockMvc.perform(get("/h2-console"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/h2-console/"));
    }
}
